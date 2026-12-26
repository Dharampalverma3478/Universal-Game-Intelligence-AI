package com.ugi.gameintelligence.ocr

/**
 * OCR text is only a suggestion. The user must review a candidate before it
 * is stored as an observation.
 */
object GameValueParser {
    private val crashMultiplier = Regex("""(?i)(?<![\w.+-])(\d+(?:[.,]\d+)?)\s*x\b""")
    private val numericToken = Regex("""(?<![\w.+-])\d+(?:[.,]\d+)?(?![\w.])""")

    fun crashCandidates(text: String): List<Double> =
        crashMultiplier.findAll(text)
            .mapNotNull { match -> parseFiniteNonNegative(match.groupValues[1]) }
            .toList()

    fun spinCandidates(text: String): List<Double> =
        numericToken.findAll(text)
            .mapNotNull { match -> parseFiniteNonNegative(match.value) }
            .toList()

    private fun parseFiniteNonNegative(raw: String): Double? =
        raw.replace(',', '.').toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
}
