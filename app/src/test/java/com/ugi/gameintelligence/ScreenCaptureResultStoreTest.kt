package com.ugi.gameintelligence

import com.ugi.gameintelligence.capture.ScreenCaptureResult
import com.ugi.gameintelligence.capture.ScreenCaptureResultStore
import com.ugi.gameintelligence.ocr.RecognizedScreenText
import com.ugi.gameintelligence.ocr.RecognizedTextLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenCaptureResultStoreTest {
    @Test
    fun publishesStructuredCaptureForAnyActiveCollector() {
        ScreenCaptureResultStore.clear()
        val recognized = RecognizedScreenText(
            text = "Result 2.5x",
            imageWidth = 1080,
            imageHeight = 2400,
            lines = listOf(RecognizedTextLine("Result 2.5x", 100, 800, 500, 860))
        )
        val expected = ScreenCaptureResult(recognized, null)

        ScreenCaptureResultStore.publish(expected.recognized, expected.error)

        assertEquals(expected, ScreenCaptureResultStore.result.value)
        ScreenCaptureResultStore.clear()
    }

    @Test
    fun publishesPermissionAndCaptureErrorsWithoutRetainingActivityCallbacks() {
        ScreenCaptureResultStore.clear()

        ScreenCaptureResultStore.publish(null, "Permission denied.")

        assertEquals(
            ScreenCaptureResult(null, "Permission denied."),
            ScreenCaptureResultStore.result.value
        )
        ScreenCaptureResultStore.clear()
    }

    @Test
    fun stoppedObserverKeepsTheLastRecognizedFrameForReview() {
        ScreenCaptureResultStore.clear()
        val lastFrame = RecognizedScreenText(
            text = "1.25x 2.40x",
            imageWidth = 1080,
            imageHeight = 2400,
            lines = listOf(RecognizedTextLine("1.25x 2.40x", 100, 700, 600, 760))
        )

        ScreenCaptureResultStore.publish(lastFrame, "Observation stopped by you.", isStopped = true)

        assertEquals(ScreenCaptureResult(lastFrame, "Observation stopped by you.", isStopped = true), ScreenCaptureResultStore.result.value)
        ScreenCaptureResultStore.clear()
    }

    @Test
    fun clearRemovesThePreviousOneShotResult() {
        ScreenCaptureResultStore.publish(
            RecognizedScreenText("old text", 10, 10, emptyList()),
            null
        )

        ScreenCaptureResultStore.clear()

        assertNull(ScreenCaptureResultStore.result.value)
    }
}
