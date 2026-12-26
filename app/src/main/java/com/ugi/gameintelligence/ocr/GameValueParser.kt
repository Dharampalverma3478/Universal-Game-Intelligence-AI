package com.ugi.gameintelligence.ocr

/**
 * Compatibility facade for the UI. OCR output is only a suggestion and must
 * be reviewed by the user before it is stored.
 */
object GameValueParser {
    fun crashCandidates(text: String): List<Double> =
        GameScreenAnalyzer.crashCandidates(text).map { it.value }

    fun spinCandidates(text: String): List<Double> =
        GameScreenAnalyzer.spinCandidates(text).map { it.value }
}
