package com.ugi.gameintelligence.core.domain

/**
 * A user-authorized observation recorded from a supported game screen or entered manually.
 * Values describe past observations only; they are not predictions of future outcomes.
 */
enum class GameType {
    CRASH,
    SPIN
}

enum class ObservationSource {
    MANUAL,
    SCREEN_OCR
}

data class GameObservation(
    val gameType: GameType,
    val value: Double,
    val observedAtEpochMillis: Long,
    val source: ObservationSource,
    val confidence: Double,
    val isVerified: Boolean = false,
    val id: Long = 0L
) {
    init {
        require(value.isFinite()) { "Observation value must be finite." }
        require(value >= 0.0) { "Observation value cannot be negative." }
        require(observedAtEpochMillis >= 0L) { "Observation timestamp cannot be negative." }
        require(confidence.isFinite() && confidence in 0.0..1.0) {
            "Confidence must be between 0.0 and 1.0."
        }
    }
}
