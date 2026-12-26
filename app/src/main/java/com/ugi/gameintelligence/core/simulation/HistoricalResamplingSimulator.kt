package com.ugi.gameintelligence.core.simulation

import kotlin.random.Random

/**
 * A bootstrap-style demonstration that repeatedly resamples the user's recorded values.
 *
 * This is a description of what resampling the existing dataset produces. It is not a
 * forecast, probability model, or prediction of any future game result.
 */
data class ResamplingReport(
    val historyCount: Int,
    val trialCount: Int,
    val averageOfSimulatedMeans: Double,
    val medianOfSimulatedMeans: Double,
    val lowestSimulatedMean: Double,
    val highestSimulatedMean: Double
)

object HistoricalResamplingSimulator {
    /**
     * For each trial, draws [history.size] values with replacement and records their mean.
     * Pass a seeded [Random] in tests to make results reproducible.
     */
    fun simulate(
        history: List<Double>,
        trialCount: Int = 1_000,
        random: Random = Random.Default
    ): ResamplingReport {
        require(history.isNotEmpty()) { "At least one historical value is required." }
        require(history.all { it.isFinite() }) { "Historical values must be finite." }
        require(trialCount in 1..10_000) { "Trial count must be between 1 and 10,000." }

        val means = List(trialCount) {
            var total = 0.0
            repeat(history.size) {
                total += history[random.nextInt(history.size)]
            }
            total / history.size
        }.sorted()

        val middle = means.size / 2
        val median = if (means.size % 2 == 0) {
            means[middle - 1] / 2.0 + means[middle] / 2.0
        } else {
            means[middle]
        }

        return ResamplingReport(
            historyCount = history.size,
            trialCount = trialCount,
            averageOfSimulatedMeans = means.average(),
            medianOfSimulatedMeans = median,
            lowestSimulatedMean = means.first(),
            highestSimulatedMean = means.last()
        )
    }
}
