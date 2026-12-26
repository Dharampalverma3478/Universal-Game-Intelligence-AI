package com.ugi.gameintelligence.core.statistics

/**
 * Describes a finite collection of historical values. This class deliberately makes
 * no prediction or claim about future game outcomes.
 */
data class StatisticsSummary(
    val count: Int,
    val mean: Double,
    val median: Double,
    val minimum: Double,
    val maximum: Double,
    /** Sample standard deviation; null when fewer than two values are available. */
    val sampleStandardDeviation: Double?
)

object DescriptiveStatistics {
    fun summarize(values: Iterable<Double>): StatisticsSummary? {
        val sorted = values.toList()
        if (sorted.isEmpty()) return null
        require(sorted.all { it.isFinite() }) { "All values must be finite." }

        val ordered = sorted.sorted()
        val count = ordered.size
        val mean = ordered.average()
        val middle = count / 2
        val median = if (count % 2 == 0) {
            ordered[middle - 1] / 2.0 + ordered[middle] / 2.0
        } else {
            ordered[middle]
        }
        val variance = if (count > 1) {
            ordered.sumOf { value ->
                val difference = value - mean
                difference * difference
            } / (count - 1)
        } else {
            null
        }

        return StatisticsSummary(
            count = count,
            mean = mean,
            median = median,
            minimum = ordered.first(),
            maximum = ordered.last(),
            sampleStandardDeviation = variance?.let(::sqrt)
        )
    }

    private fun sqrt(value: Double): Double = kotlin.math.sqrt(value)
}
