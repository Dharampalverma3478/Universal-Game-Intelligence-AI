package com.ugi.gameintelligence

import com.ugi.gameintelligence.ocr.GameScreenAnalyzer
import com.ugi.gameintelligence.ocr.GameValueKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameScreenAnalyzerTest {
    @Test
    fun extractsCrashMultipliersAcrossDifferentTextStyles() {
        val found = GameScreenAnalyzer.crashCandidates(
            "ROUND 41\nLast result: 2.45x\nWIN 8,5 X\nMultiplier × 12"
        )
        assertEquals(listOf(2.45, 8.5, 12.0), found.map { it.value })
        assertTrue(found.all { it.kind == GameValueKind.MULTIPLIER })
    }

    @Test
    fun retainsLineAndTokenContextForReview() {
        val candidate = GameScreenAnalyzer.crashCandidates(
            "Balance 500\nLast round multiplier: 3,25 X"
        ).single()
        assertEquals("3,25", candidate.rawToken.removeSuffix("X").trim())
        assertEquals(1, candidate.lineIndex)
        assertEquals("Last round multiplier: 3,25 X", candidate.lineText)
    }

    @Test
    fun extractsGeneralNumbersWithoutAssumingASpecificSpinLayout() {
        val found = GameScreenAnalyzer.spinCandidates(
            "RESULT\nNumber 7\nRecent: 18.5 | 0\nRound ID: 20261226"
        )
        assertEquals(listOf(7.0, 18.5, 0.0, 20261226.0), found.map { it.value })
    }

    @Test
    fun excludesSignedAndEmbeddedNumbers() {
        val found = GameScreenAnalyzer.spinCandidates(
            "v2 build1.5 score -3.5 bonus +6.0 result 8"
        )
        assertEquals(listOf(8.0), found.map { it.value })
    }

    @Test
    fun ignoresMalformedAndNonFiniteLikeTokens() {
        assertTrue(GameScreenAnalyzer.crashCandidates("1..5x -4x NaNx").isEmpty())
        assertTrue(GameScreenAnalyzer.spinCandidates("NaN Infinity -2").isEmpty())
    }

    @Test
    fun keepsRepeatedCandidatesRatherThanSilentlyDroppingScreenOccurrences() {
        assertEquals(
            listOf(2.0, 2.0),
            GameScreenAnalyzer.crashCandidates("Previous 2x\nCurrent 2x").map { it.value }
        )
    }
}
