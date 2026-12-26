package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.statistics.DescriptiveStatistics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class DescriptiveStatisticsTest {
    @Test
    fun emptyInputReturnsNull() {
        assertNull(DescriptiveStatistics.summarize(emptyList()))
    }

    @Test
    fun oddSizedInputCalculatesSummary() {
        val result = DescriptiveStatistics.summarize(listOf(3.0, 1.0, 2.0))!!

        assertEquals(3, result.count)
        assertEquals(2.0, result.mean, 0.000001)
        assertEquals(2.0, result.median, 0.000001)
        assertEquals(1.0, result.minimum, 0.000001)
        assertEquals(3.0, result.maximum, 0.000001)
        assertEquals(1.0, result.sampleStandardDeviation!!, 0.000001)
    }

    @Test
    fun evenSizedInputCalculatesMedian() {
        val result = DescriptiveStatistics.summarize(listOf(1.0, 2.0, 3.0, 4.0))!!
        assertEquals(2.5, result.median, 0.000001)
        assertEquals(2.5, result.mean, 0.000001)
    }

    @Test
    fun oneValueHasNoSampleDeviation() {
        val result = DescriptiveStatistics.summarize(listOf(7.0))!!
        assertNull(result.sampleStandardDeviation)
    }

    @Test
    fun nonFiniteValuesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            DescriptiveStatistics.summarize(listOf(1.0, Double.NaN))
        }
    }
}
