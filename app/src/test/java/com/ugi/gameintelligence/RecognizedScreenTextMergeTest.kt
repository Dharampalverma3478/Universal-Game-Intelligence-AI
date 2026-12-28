package com.ugi.gameintelligence

import com.ugi.gameintelligence.ocr.RecognizedScreenText
import com.ugi.gameintelligence.ocr.RecognizedTextLine
import com.ugi.gameintelligence.ocr.GameScreenAnalyzer
import com.ugi.gameintelligence.ocr.mergeRecognizedScreenText
import org.junit.Assert.assertEquals
import org.junit.Test

class RecognizedScreenTextMergeTest {
    @Test
    fun mergesLatinAndDevanagariLinesInScreenOrderAndKeepsGeometry() {
        val latin = RecognizedScreenText(
            text = "WINNER 2.5x",
            imageWidth = 1080,
            imageHeight = 1920,
            lines = listOf(RecognizedTextLine("WINNER 2.5x", 100, 300, 400, 360))
        )
        val devanagari = RecognizedScreenText(
            text = "परिणाम ७",
            imageWidth = 1080,
            imageHeight = 1920,
            lines = listOf(RecognizedTextLine("परिणाम ७", 100, 420, 300, 480))
        )

        val merged = mergeRecognizedScreenText(listOf(latin, devanagari), 1080, 1920)

        assertEquals(listOf("WINNER 2.5x", "परिणाम ७"), merged.lines.map { it.text })
        assertEquals("WINNER 2.5x\nपरिणाम ७", merged.text)
        assertEquals(100, merged.lines[0].left)
        assertEquals(420, merged.lines[1].top)
        assertEquals(1080, merged.imageWidth)
        assertEquals(1920, merged.imageHeight)
        assertEquals(2.5, GameScreenAnalyzer.crashCandidates(merged).single().value, 0.0)
        assertEquals(7.0, GameScreenAnalyzer.spinCandidates(merged).single().value, 0.0)
    }

    @Test
    fun removesOnlyExactDuplicateLinesAndKeepsRepeatedValuesAtDifferentPositions() {
        val line = RecognizedTextLine("7", 10, 20, 30, 40)
        val repeated = RecognizedTextLine("7", 10, 80, 30, 100)

        val merged = mergeRecognizedScreenText(
            listOf(
                RecognizedScreenText("7", 100, 200, listOf(line, repeated)),
                RecognizedScreenText("7", 100, 200, listOf(line))
            ),
            100,
            200
        )

        assertEquals(listOf(line, repeated), merged.lines)
    }

    @Test
    fun keepsSuccessfulScriptWhenOtherRecognizerReturnsNoLines() {
        val latin = RecognizedScreenText(
            "CRASH 3.5x", 500, 900,
            listOf(RecognizedTextLine("CRASH 3.5x", 1, 2, 3, 4))
        )
        val merged = mergeRecognizedScreenText(
            listOf(latin, RecognizedScreenText("", 500, 900, emptyList())),
            500,
            900
        )
        assertEquals(listOf("CRASH 3.5x"), merged.lines.map { it.text })
    }
}
