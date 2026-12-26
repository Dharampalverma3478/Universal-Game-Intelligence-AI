package com.ugi.gameintelligence.crash

import com.ugi.gameintelligence.core.analysis.AnalysisReport
import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.statistics.DescriptiveStatistics

/**
 * Summarizes recorded Crash values only. It does not predict multipliers or outcomes.
 */
object CrashAnalysisEngine {
    fun analyze(observations: Iterable<GameObservation>): AnalysisReport {
        val crashValues = observations
            .asSequence()
            .filter { it.gameType == GameType.CRASH }
            .map { it.value }
            .toList()

        return AnalysisReport(
            gameTypeLabel = "Crash",
            observationCount = crashValues.size,
            statistics = DescriptiveStatistics.summarize(crashValues)
        )
    }
}
