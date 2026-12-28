package com.ugi.gameintelligence.crash

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType

/**
 * Describes the distribution of already-recorded Crash multipliers.
 *
 * These historical frequencies are not probabilities for the next round. Crash
 * outcomes may be independent, and this report must never be presented as a forecast.
 */
data class MultiplierBand(
    val label: String,
    val lowerInclusive: Double,
    val upperExclusive: Double?,
    val count: Int,
    val percentageOfRecorded: Double
)

data class CrashDistributionReport(
    val observationCount: Int,
    val bands: List<MultiplierBand>,
    val historicalMedian: Double?,
    val historicalMean: Double?
)

object CrashDistributionAnalysis {
    private data class BandDefinition(
        val label: String,
        val lower: Double,
        val upper: Double?
    )

    private val definitions = listOf(
        BandDefinition("Below 1.50x", 0.0, 1.5),
        BandDefinition("1.50x–1.99x", 1.5, 2.0),
        BandDefinition("2.00x–4.99x", 2.0, 5.0),
        BandDefinition("5.00x–9.99x", 5.0, 10.0),
        BandDefinition("10.00x+", 10.0, null)
    )

    fun analyze(observations: Iterable<GameObservation>): CrashDistributionReport {
        val values = observations
            .asSequence()
            .filter { it.gameType == GameType.CRASH }
            .map { it.value }
            .toList()

        require(values.all { it.isFinite() && it >= 0.0 }) {
            "Crash observations must be finite and non-negative."
        }

        val sorted = values.sorted()
        val count = sorted.size
        val bands = definitions.map { definition ->
            val bandCount = sorted.count { value ->
                value >= definition.lower &&
                    (definition.upper == null || value < definition.upper)
            }
            MultiplierBand(
                label = definition.label,
                lowerInclusive = definition.lower,
                upperExclusive = definition.upper,
                count = bandCount,
                percentageOfRecorded = if (count == 0) 0.0 else bandCount * 100.0 / count
            )
        }
        val median = when {
            count == 0 -> null
            count % 2 == 1 -> sorted[count / 2]
            else -> sorted[count / 2 - 1] / 2.0 + sorted[count / 2] / 2.0
        }

        return CrashDistributionReport(
            observationCount = count,
            bands = bands,
            historicalMedian = median,
            historicalMean = sorted.takeIf { it.isNotEmpty() }?.average()
        )
    }
}
