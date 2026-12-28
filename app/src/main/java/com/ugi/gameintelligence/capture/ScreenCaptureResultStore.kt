package com.ugi.gameintelligence.capture

import com.ugi.gameintelligence.ocr.RecognizedScreenText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the single in-flight capture result independently of an Activity instance.
 * This prevents the service callback from retaining a destroyed Activity or Compose lambda.
 */
data class ScreenCaptureResult(
    val recognized: RecognizedScreenText?,
    val error: String?,
    val isStopped: Boolean = false
)

object ScreenCaptureResultStore {
    private val mutableResult = MutableStateFlow<ScreenCaptureResult?>(null)
    val result: StateFlow<ScreenCaptureResult?> = mutableResult.asStateFlow()

    fun publish(recognized: RecognizedScreenText?, error: String?, isStopped: Boolean = false) {
        mutableResult.value = ScreenCaptureResult(recognized, error, isStopped)
    }

    fun clear() {
        mutableResult.value = null
    }
}
