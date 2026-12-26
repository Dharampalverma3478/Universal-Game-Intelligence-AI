package com.ugi.gameintelligence

import com.ugi.gameintelligence.ocr.GameValueParser
import org.junit.Assert.assertEquals
import org.junit.Test

class GameValueParserTest {
    @Test
    fun parsesCrashMultipliersAndDecimalComma() {
        assertEquals(listOf(1.25, 12.0), GameValueParser.crashCandidates("1.25x 12x 8 players"))
        assertEquals(listOf(2.5), GameValueParser.crashCandidates("Result: 2,5X"))
    }

    @Test
    fun ignoresNumbersWithoutCrashMultiplierSuffix() {
        assertEquals(emptyList<Double>(), GameValueParser.crashCandidates("Round 12, balance 450"))
    }

    @Test
    fun ignoresNegativeCrashMultipliers() {
        assertEquals(emptyList<Double>(), GameValueParser.crashCandidates("-2.5x"))
    }

    @Test
    fun parsesSpinNumericTokens() {
        assertEquals(listOf(7.0, 18.5, 0.0), GameValueParser.spinCandidates("Result 7; next 18.5; last 0"))
    }

    @Test
    fun ignoresNegativeAndNonFiniteValues() {
        assertEquals(emptyList<Double>(), GameValueParser.spinCandidates("-3 NaN Infinity"))
    }

    @Test
    fun parsesSpinDecimalCommaAndPreservesReadingOrder() {
        assertEquals(
            listOf(3.5, 4.25, 9.0),
            GameValueParser.spinCandidates("First 3,5; second 4.25; third 9")
        )
    }

    @Test
    fun doesNotExtractDigitsEmbeddedInWordsOrSignedValues() {
        assertEquals(
            listOf(8.0),
            GameValueParser.spinCandidates("v2 build 1.5 score -3.5 bonus +6.0 result 8")
        )
    }

    @Test
    fun ignoresMalformedCrashMultiplierTokens() {
        assertEquals(
            listOf(2.0),
            GameValueParser.crashCandidates("bad 1..5x signed -4x valid 2x")
        )
    }
}
