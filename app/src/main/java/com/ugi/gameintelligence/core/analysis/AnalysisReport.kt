package com.ugi.gameintelligence.core.analysis

import com.ugi.gameintelligence.core.statistics.StatisticsSummary

/**
 * A summary of recorded historical observations. It is descriptive, not predictive.
 */
data class AnalysisReport(
    val gameTypeLabel: String,
    val observationCount: Int,
    val statistics: StatisticsSummary?
) {
    val hasEnoughData: Boolean
        get() = observationCount > 0
}
