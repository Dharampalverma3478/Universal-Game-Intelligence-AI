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
            "ROUND 41\nLast result: 2.45x\nWIN 8,5 X\nMultiplier 12×"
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
    @Test
    fun structuredSpinCandidatesRetainBoundsAndRankResultContextAboveAccountNumbers() {
        val screen = com.ugi.gameintelligence.ocr.RecognizedScreenText(
            text = "Balance 500\nWinning result 7\nRound ID 20261226",
            imageWidth = 1000,
            imageHeight = 2000,
            lines = listOf(
                com.ugi.gameintelligence.ocr.RecognizedTextLine("Balance 500", 10, 100, 180, 150),
                com.ugi.gameintelligence.ocr.RecognizedTextLine("Winning result 7", 300, 900, 700, 1000),
                com.ugi.gameintelligence.ocr.RecognizedTextLine("Round ID 20261226", 10, 1800, 300, 1850)
            )
        )

        val found = GameScreenAnalyzer.spinCandidates(screen)
        assertEquals(listOf(500.0, 7.0, 20261226.0), found.map { it.value })
        assertTrue(found[1].relevanceScore > found[0].relevanceScore)
        assertTrue(found[1].relevanceScore > found[2].relevanceScore)
        assertEquals(300, found[1].left)
        assertEquals(900, found[1].top)
        assertTrue(found[1].contextHints.contains("winning"))
        assertTrue(found[2].contextHints.contains("not:round id"))
    }

    @Test
    fun structuredCrashCandidatesPreserveBoundingBoxAndMultiplierContext() {
        val screen = com.ugi.gameintelligence.ocr.RecognizedScreenText(
            text = "Multiplier 3.5x",
            imageWidth = 800,
            imageHeight = 1600,
            lines = listOf(
                com.ugi.gameintelligence.ocr.RecognizedTextLine(
                    "Multiplier 3.5x", 250, 700, 550, 760
                )
            )
        )

        val candidate = GameScreenAnalyzer.crashCandidates(screen).single()
        assertEquals(3.5, candidate.value, 0.0)
        assertEquals(250, candidate.left)
        assertEquals(550, candidate.right)
        assertTrue(candidate.relevanceScore >= 3)
    }

    @Test
    fun usesAdjacentLabelsWhenValueIsOnItsOwnOcrLine() {
        val screen = com.ugi.gameintelligence.ocr.RecognizedScreenText(
            text = "RESULT\n7\n---\nBALANCE\n500",
            imageWidth = 400,
            imageHeight = 800,
            lines = listOf(
                com.ugi.gameintelligence.ocr.RecognizedTextLine("RESULT", 100, 100, 300, 140),
                com.ugi.gameintelligence.ocr.RecognizedTextLine("7", 150, 150, 180, 190),
                com.ugi.gameintelligence.ocr.RecognizedTextLine("---", 100, 200, 300, 220),
                com.ugi.gameintelligence.ocr.RecognizedTextLine("BALANCE", 100, 500, 300, 540),
                com.ugi.gameintelligence.ocr.RecognizedTextLine("500", 150, 550, 190, 590)
            )
        )

        val found = GameScreenAnalyzer.spinCandidates(screen)
        val resultValue = found.single { it.value == 7.0 }
        val balanceValue = found.single { it.value == 500.0 }
        assertTrue(resultValue.relevanceScore > balanceValue.relevanceScore)
        assertTrue(resultValue.contextHints.contains("near:result"))
        assertTrue(balanceValue.contextHints.contains("not-near:balance"))
    }

    @Test
    fun missingBoundingBoxesDoNotInventPositionScores() {
        val screen = com.ugi.gameintelligence.ocr.RecognizedScreenText(
            text = "Result 9",
            imageWidth = 100,
            imageHeight = 100,
            lines = listOf(
                com.ugi.gameintelligence.ocr.RecognizedTextLine("Result 9", null, null, null, null)
            )
        )

        val candidate = GameScreenAnalyzer.spinCandidates(screen).single()
        assertEquals(3, candidate.relevanceScore)
        assertEquals(null, candidate.left)
    }

    @Test
    fun normalizesDevanagariDigitsAndUsesHindiResultContext() {
        val spin = GameScreenAnalyzer.spinCandidates("परिणाम\\n७").single()
        assertEquals(7.0, spin.value, 0.0)
        assertTrue(spin.contextHints.contains("near:परिणाम"))

        val crash = GameScreenAnalyzer.crashCandidates("विजेता २.५x").single()
        assertEquals(2.5, crash.value, 0.0)
        assertTrue(crash.contextHints.contains("विजेता"))
    }

}
