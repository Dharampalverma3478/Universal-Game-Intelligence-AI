package com.ugi.gameintelligence

import com.ugi.gameintelligence.capture.ScreenCaptureResult
import com.ugi.gameintelligence.capture.ScreenCaptureResultStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenCaptureResultStoreTest {
    @Test
    fun publishesCompletedCaptureForAnyActiveCollector() {
        ScreenCaptureResultStore.clear()
        val expected = ScreenCaptureResult("Result 2.5x", null)

        ScreenCaptureResultStore.publish(expected.text, expected.error)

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
    fun clearRemovesThePreviousOneShotResult() {
        ScreenCaptureResultStore.publish("old text", null)

        ScreenCaptureResultStore.clear()

        assertNull(ScreenCaptureResultStore.result.value)
    }
}
