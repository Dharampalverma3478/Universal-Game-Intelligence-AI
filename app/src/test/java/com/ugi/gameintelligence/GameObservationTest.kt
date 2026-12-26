package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class GameObservationTest {
    @Test
    fun validManualObservationIsAccepted() {
        val observation = GameObservation(
            gameType = GameType.CRASH,
            value = 2.5,
            observedAtEpochMillis = 1_000L,
            source = ObservationSource.MANUAL,
            confidence = 1.0
        )

        assertEquals(GameType.CRASH, observation.gameType)
        assertEquals(2.5, observation.value, 0.0)
        assertFalse(observation.isVerified)
    }

    @Test
    fun nonFiniteObservationValueIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            GameObservation(
                gameType = GameType.SPIN,
                value = Double.NaN,
                observedAtEpochMillis = 1L,
                source = ObservationSource.MANUAL,
                confidence = 1.0
            )
        }
    }

    @Test
    fun negativeObservationValueIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            GameObservation(
                gameType = GameType.CRASH,
                value = -0.1,
                observedAtEpochMillis = 1L,
                source = ObservationSource.MANUAL,
                confidence = 1.0
            )
        }
    }

    @Test
    fun negativeTimestampIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            GameObservation(
                gameType = GameType.CRASH,
                value = 1.5,
                observedAtEpochMillis = -1L,
                source = ObservationSource.MANUAL,
                confidence = 1.0
            )
        }
    }

    @Test
    fun confidenceOutsideZeroToOneIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            GameObservation(
                gameType = GameType.SPIN,
                value = 10.0,
                observedAtEpochMillis = 1L,
                source = ObservationSource.SCREEN_OCR,
                confidence = 1.1
            )
        }
    }
}
