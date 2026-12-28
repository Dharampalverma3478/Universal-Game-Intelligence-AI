package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.crash.CrashDistributionAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashDistributionAnalysisTest {
    private fun observation(type: GameType, value: Double, time: Long) = GameObservation(
        gameType = type,
        value = value,
        observedAtEpochMillis = time,
        source = ObservationSource.MANUAL,
        confidence = 1.0,
        isVerified = true
    )

    @Test
    fun countsValuesInCorrectHistoricalBandsAndExcludesOtherGameTypes() {
        val report = CrashDistributionAnalysis.analyze(
            listOf(
                observation(GameType.CRASH, 1.2, 1L),
                observation(GameType.CRASH, 1.5, 2L),
                observation(GameType.CRASH, 2.0, 3L),
                observation(GameType.CRASH, 5.0, 4L),
                observation(GameType.CRASH, 10.0, 5L),
                observation(GameType.SPIN, 100.0, 6L)
            )
        )

        assertEquals(5, report.observationCount)
        assertEquals(listOf(1, 1, 1, 1, 1), report.bands.map { it.count })
        assertTrue(report.bands.all { kotlin.math.abs(it.percentageOfRecorded - 20.0) < 0.000001 })
        assertEquals(2.0, report.historicalMedian!!, 0.000001)
        assertEquals(3.94, report.historicalMean!!, 0.000001)
    }

    @Test
    fun emptyHistoryReturnsZeroCountsAndPercentages() {
        val report = CrashDistributionAnalysis.analyze(emptyList())

        assertEquals(0, report.observationCount)
        assertTrue(report.bands.all { it.count == 0 && it.percentageOfRecorded == 0.0 })
        assertEquals(null, report.historicalMedian)
        assertEquals(null, report.historicalMean)
    }
}
