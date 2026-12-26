package com.ugi.gameintelligence.ocr

/**
 * Game-agnostic extraction from OCR text.
 *
 * It deliberately preserves the source line and token instead of claiming that
 * a number is the actual game result. Different games can place unrelated
 * numbers on the same screen, so the UI must keep candidates reviewable.
 */
enum class GameValueKind {
    MULTIPLIER,
    NUMBER
}

data class GameValueCandidate(
    val value: Double,
    val rawToken: String,
    val lineIndex: Int,
    val lineText: String,
    val kind: GameValueKind
)

object GameScreenAnalyzer {
    private val multiplierPattern = Regex(
        """(?i)(?<![\p{L}\p{N}_.+-])(\d+(?:[.,]\d+)?)\s*[x×](?![\p{L}\p{N}])"""
    )
    private val numberPattern = Regex(
        """(?<![\p{L}\p{N}_.+-])\d+(?:[.,]\d+)?(?![\p{L}\p{N}.])"""
    )

    fun crashCandidates(text: String): List<GameValueCandidate> =
        extract(text, multiplierPattern, GameValueKind.MULTIPLIER) { it.groupValues[1] }

    fun spinCandidates(text: String): List<GameValueCandidate> =
        extract(text, numberPattern, GameValueKind.NUMBER) { it.value }

    private fun extract(
        text: String,
        pattern: Regex,
        kind: GameValueKind,
        token: (MatchResult) -> String
    ): List<GameValueCandidate> = buildList {
        text.lineSequence().forEachIndexed { lineIndex, originalLine ->
            // OCR engines may render the multiplier suffix as a multiplication sign.
            val line = originalLine.replace('×', 'x')
            pattern.findAll(line).forEach { match ->
                val raw = token(match)
                val value = raw.replace(',', '.').toDoubleOrNull()
                    ?.takeIf { it.isFinite() && it >= 0.0 }
                    ?: return@forEach
                add(
                    GameValueCandidate(
                        value = value,
                        rawToken = match.value,
                        lineIndex = lineIndex,
                        lineText = originalLine.trim(),
                        kind = kind
                    )
                )
            }
        }
    }
}
