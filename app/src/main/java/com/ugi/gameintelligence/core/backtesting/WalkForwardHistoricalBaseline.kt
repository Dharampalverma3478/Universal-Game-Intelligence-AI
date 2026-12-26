package com.ugi.gameintelligence.core.backtesting

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import kotlin.math.abs

/**
 * Evaluates a simple historical-mean baseline in chronological order.
 *
 * Each evaluated timestamp is compared only with observations from strictly earlier
 * timestamps. All records sharing a timestamp are held out together to prevent
 * same-time information leakage. This is retrospective descriptive evaluation, not
 * a forecast, betting signal, or claim about future outcomes.
 */
data class WalkForwardBacktestReport(
    val gameType: GameType,
    val trainingObservationCount: Int,
    val evaluatedObservationCount: Int,
    val meanAbsoluteError: Double,
    val medianAbsoluteError: Double,
    val minimumAbsoluteError: Double,
    val maximumAbsoluteError: Double
)

object WalkForwardHistoricalBaseline {
    fun evaluate(
        observations: List<GameObservation>,
        gameType: GameType,
        minimumTrainingObservations: Int = 5
    ): WalkForwardBacktestReport? {
        require(minimumTrainingObservations >= 1) {
            "Minimum training observation count must be at least one."
        }

        val history = observations
            .filter { it.gameType == gameType }
            .sortedWith(compareBy<GameObservation> { it.observedAtEpochMillis }.thenBy { it.id })

        if (history.isEmpty()) return null

        val errors = mutableListOf<Double>()
        var priorValues = mutableListOf<Double>()
        var trainingCount = 0

        history.groupBy { it.observedAtEpochMillis }
            .toSortedMap()
            .values
            .forEach { sameTimestamp ->
                if (trainingCount >= minimumTrainingObservations) {
                    val historicalMean = priorValues.average()
                    sameTimestamp.forEach { observation ->
                        errors += abs(observation.value - historicalMean)
                    }
                }
                priorValues.addAll(sameTimestamp.map { it.value })
                trainingCount += sameTimestamp.size
            }

        if (errors.isEmpty()) return null

        val orderedErrors = errors.sorted()
        val middle = orderedErrors.size / 2
        val median = if (orderedErrors.size % 2 == 0) {
            orderedErrors[middle - 1] / 2.0 + orderedErrors[middle] / 2.0
        } else {
            orderedErrors[middle]
        }

        return WalkForwardBacktestReport(
            gameType = gameType,
            trainingObservationCount = trainingCount - errors.size,
            evaluatedObservationCount = errors.size,
            meanAbsoluteError = errors.average(),
            medianAbsoluteError = median,
            minimumAbsoluteError = orderedErrors.first(),
            maximumAbsoluteError = orderedErrors.last()
        )
    }
}
