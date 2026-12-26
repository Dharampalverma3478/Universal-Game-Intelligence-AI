package com.ugi.gameintelligence.ocr

/**
 * Compatibility facade for older text-only callers. OCR output is a suggestion
 * and must be reviewed by the user before it is stored.
 */
object GameValueParser {
    fun crashCandidates(text: String): List<Double> =
        GameScreenAnalyzer.crashCandidates(text).map { it.value }

    fun spinCandidates(text: String): List<Double> =
        GameScreenAnalyzer.spinCandidates(text).map { it.value }

    fun crashCandidates(screen: RecognizedScreenText): List<GameValueCandidate> =
        GameScreenAnalyzer.crashCandidates(screen)

    fun spinCandidates(screen: RecognizedScreenText): List<GameValueCandidate> =
        GameScreenAnalyzer.spinCandidates(screen)
}
