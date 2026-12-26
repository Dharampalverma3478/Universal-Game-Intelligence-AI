package com.ugi.gameintelligence.spin

import com.ugi.gameintelligence.core.analysis.AnalysisReport
import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.statistics.DescriptiveStatistics

/**
 * Summarizes recorded Spin values only. It does not predict random results.
 */
object SpinAnalysisEngine {
    fun analyze(observations: Iterable<GameObservation>): AnalysisReport {
        val spinValues = observations
            .asSequence()
            .filter { it.gameType == GameType.SPIN }
            .map { it.value }
            .toList()

        return AnalysisReport(
            gameTypeLabel = "Spin",
            observationCount = spinValues.size,
            statistics = DescriptiveStatistics.summarize(spinValues)
        )
    }
}
