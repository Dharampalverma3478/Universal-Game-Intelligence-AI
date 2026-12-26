package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.simulation.HistoricalResamplingSimulator
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoricalResamplingSimulatorTest {
    @Test
    fun singleValueHistoryAlwaysResamplesToSameMean() {
        val report = HistoricalResamplingSimulator.simulate(
            history = listOf(2.5),
            trialCount = 50,
            random = Random(7)
        )

        assertEquals(1, report.historyCount)
        assertEquals(50, report.trialCount)
        assertEquals(2.5, report.averageOfSimulatedMeans, 0.0)
        assertEquals(2.5, report.medianOfSimulatedMeans, 0.0)
        assertEquals(2.5, report.lowestSimulatedMean, 0.0)
        assertEquals(2.5, report.highestSimulatedMean, 0.0)
    }

    @Test
    fun seededRandomProducesRepeatableReport() {
        val history = listOf(1.0, 2.0, 4.0, 8.0)
        val first = HistoricalResamplingSimulator.simulate(history, 200, Random(42))
        val second = HistoricalResamplingSimulator.simulate(history, 200, Random(42))

        assertEquals(first, second)
        assertTrue(first.lowestSimulatedMean <= first.averageOfSimulatedMeans)
        assertTrue(first.averageOfSimulatedMeans <= first.highestSimulatedMean)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyHistory() {
        HistoricalResamplingSimulator.simulate(emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonFiniteHistory() {
        HistoricalResamplingSimulator.simulate(listOf(1.0, Double.NaN))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsExcessiveTrialCount() {
        HistoricalResamplingSimulator.simulate(listOf(1.0), 10_001)
    }
}
