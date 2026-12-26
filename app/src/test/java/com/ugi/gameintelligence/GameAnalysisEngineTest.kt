package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.crash.CrashAnalysisEngine
import com.ugi.gameintelligence.spin.SpinAnalysisEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameAnalysisEngineTest {
    private fun observation(type: GameType, value: Double, time: Long) = GameObservation(
        gameType = type,
        value = value,
        observedAtEpochMillis = time,
        source = ObservationSource.MANUAL,
        confidence = 1.0,
        isVerified = true
    )

    @Test
    fun crashEngineOnlySummarizesCrashObservations() {
        val report = CrashAnalysisEngine.analyze(
            listOf(
                observation(GameType.CRASH, 1.5, 1L),
                observation(GameType.SPIN, 20.0, 2L),
                observation(GameType.CRASH, 2.5, 3L)
            )
        )

        assertEquals("Crash", report.gameTypeLabel)
        assertEquals(2, report.observationCount)
        assertEquals(2.0, report.statistics?.mean ?: 0.0, 0.000001)
    }

    @Test
    fun spinEngineOnlySummarizesSpinObservations() {
        val report = SpinAnalysisEngine.analyze(
            listOf(
                observation(GameType.CRASH, 3.0, 1L),
                observation(GameType.SPIN, 10.0, 2L),
                observation(GameType.SPIN, 30.0, 3L)
            )
        )

        assertEquals("Spin", report.gameTypeLabel)
        assertEquals(2, report.observationCount)
        assertEquals(20.0, report.statistics?.mean ?: 0.0, 0.000001)
    }

    @Test
    fun emptyHistoryReturnsNoStatistics() {
        val crash = CrashAnalysisEngine.analyze(emptyList())
        val spin = SpinAnalysisEngine.analyze(emptyList())

        assertEquals(0, crash.observationCount)
        assertEquals(0, spin.observationCount)
        assertNull(crash.statistics)
        assertNull(spin.statistics)
    }
}
