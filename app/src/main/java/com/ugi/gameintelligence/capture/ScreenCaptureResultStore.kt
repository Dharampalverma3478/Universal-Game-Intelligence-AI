package com.ugi.gameintelligence.capture

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the single in-flight capture result independently of an Activity instance.
 * This prevents the service callback from retaining a destroyed Activity or Compose lambda.
 */
data class ScreenCaptureResult(
    val text: String?,
    val error: String?
)

object ScreenCaptureResultStore {
    private val mutableResult = MutableStateFlow<ScreenCaptureResult?>(null)
    val result: StateFlow<ScreenCaptureResult?> = mutableResult.asStateFlow()

    fun publish(text: String?, error: String?) {
        mutableResult.value = ScreenCaptureResult(text, error)
    }

    fun clear() {
        mutableResult.value = null
    }
}