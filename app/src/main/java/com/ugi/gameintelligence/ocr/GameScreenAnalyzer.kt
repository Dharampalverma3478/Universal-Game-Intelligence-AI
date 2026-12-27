package com.ugi.gameintelligence.ocr

/**
 * Game-agnostic extraction from OCR text.
 *
 * Context and screen position only rank suggestions; they never certify that a
 * number is a game result. The user must review every candidate before saving.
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
    val kind: GameValueKind,
    val left: Int? = null,
    val top: Int? = null,
    val right: Int? = null,
    val bottom: Int? = null,
    val relevanceScore: Int = 0,
    val contextHints: List<String> = emptyList()
)

object GameScreenAnalyzer {
    private fun normalizeDevanagariDigits(value: String): String = buildString(value.length) {
        value.forEach { char ->
            append(
                when (char) {
                    '०' -> '0'
                    '१' -> '1'
                    '२' -> '2'
                    '३' -> '3'
                    '४' -> '4'
                    '५' -> '5'
                    '६' -> '6'
                    '७' -> '7'
                    '८' -> '8'
                    '९' -> '9'
                    else -> char
                }
            )
        }
    }

    private val multiplierPattern = Regex(
        """(?i)(?<![\p{L}\p{N}_.+-])(\d+(?:[.,]\d+)?)\s*[x×](?![\p{L}\p{N}])"""
    )
    private val numberPattern = Regex(
        """(?<![\p{L}\p{N}_.+-])\d+(?:[.,]\d+)?(?![\p{L}\p{N}.])"""
    )
    private val positiveContext = Regex(
        """(?i)\b(result|winning|winner|outcome|multiplier|crash|landed|number|spin|payout)\b|परिणाम|जीत|विजेता|गुणक|क्रैश|संख्या|स्पिन|भुगतान"""
    )
    private val negativeContext = Regex(
        """(?i)\b(balance|wallet|bet|stake|deposit|withdraw|round\s*(?:id|no\.?|number)|id|coins?|credits?|history|total)\b|बैलेंस|वॉलेट|दांव|जमा|निकासी|राउंड|आईडी|सिक्के|क्रेडिट|इतिहास|कुल"""
    )

    fun crashCandidates(text: String): List<GameValueCandidate> =
        extract(text.lineSequence().map { RecognizedTextLine(it, null, null, null, null) }.toList(),
            multiplierPattern, GameValueKind.MULTIPLIER, 0, 0) { it.groupValues[1] }

    fun spinCandidates(text: String): List<GameValueCandidate> =
        extract(text.lineSequence().map { RecognizedTextLine(it, null, null, null, null) }.toList(),
            numberPattern, GameValueKind.NUMBER, 0, 0) { it.value }

    fun crashCandidates(screen: RecognizedScreenText): List<GameValueCandidate> =
        extract(screen.lines, multiplierPattern, GameValueKind.MULTIPLIER, screen.imageWidth, screen.imageHeight) {
            it.groupValues[1]
        }

    fun spinCandidates(screen: RecognizedScreenText): List<GameValueCandidate> =
        extract(screen.lines, numberPattern, GameValueKind.NUMBER, screen.imageWidth, screen.imageHeight) {
            it.value
        }

    private fun extract(
        lines: List<RecognizedTextLine>,
        pattern: Regex,
        kind: GameValueKind,
        imageWidth: Int,
        imageHeight: Int,
        token: (MatchResult) -> String
    ): List<GameValueCandidate> = buildList {
        lines.forEachIndexed { lineIndex, recognizedLine ->
            val originalLine = recognizedLine.text
            // OCR engines may render the multiplier suffix as a multiplication sign.
            val line = normalizeDevanagariDigits(originalLine.replace('×', 'x'))
            val positive = positiveContext.findAll(originalLine).map { it.value.lowercase() }.distinct().toList()
            val negative = negativeContext.findAll(originalLine).map { it.value.lowercase() }.distinct().toList()
            // Some games render a label and its value on separate OCR lines. Use
            // immediate neighbors only when the candidate's own line has no label.
            val adjacentLines = if (positive.isEmpty() && negative.isEmpty()) {
                listOfNotNull(lines.getOrNull(lineIndex - 1), lines.getOrNull(lineIndex + 1))
            } else {
                emptyList()
            }
            val nearbyPositive = adjacentLines.flatMap { adjacent ->
                positiveContext.findAll(adjacent.text).map { "near:${it.value.lowercase()}" }
            }.distinct()
            val nearbyNegative = adjacentLines.flatMap { adjacent ->
                negativeContext.findAll(adjacent.text).map { "not-near:${it.value.lowercase()}" }
            }.distinct()
            val contextScore = (positive.size * 3) - (negative.size * 2) +
                (nearbyPositive.size * 2) - (nearbyNegative.size * 2)
            val centerX = if (recognizedLine.left != null && recognizedLine.right != null && imageWidth > 0) {
                (recognizedLine.left + recognizedLine.right) / 2.0 / imageWidth
            } else null
            val centerY = if (recognizedLine.top != null && recognizedLine.bottom != null && imageHeight > 0) {
                (recognizedLine.top + recognizedLine.bottom) / 2.0 / imageHeight
            } else null
            val positionScore = if (centerX != null && centerY != null &&
                centerX in 0.15..0.85 && centerY in 0.15..0.85) 1 else 0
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
                        kind = kind,
                        left = recognizedLine.left,
                        top = recognizedLine.top,
                        right = recognizedLine.right,
                        bottom = recognizedLine.bottom,
                        relevanceScore = contextScore + positionScore,
                        contextHints = positive + negative.map { "not:$it" } +
                            nearbyPositive + nearbyNegative
                    )
                )
            }
        }
    }
}
