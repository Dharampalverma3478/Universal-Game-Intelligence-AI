package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.backtesting.WalkForwardHistoricalBaseline
import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WalkForwardHistoricalBaselineTest {
    private fun item(value: Double, time: Long, type: GameType = GameType.CRASH, id: Long = 0L) =
        GameObservation(
            id = id,
            gameType = type,
            value = value,
            observedAtEpochMillis = time,
            source = ObservationSource.MANUAL,
            confidence = 1.0,
            isVerified = true
        )

    @Test
    fun evaluatesOnlyAfterMinimumEarlierHistoryExists() {
        val report = WalkForwardHistoricalBaseline.evaluate(
            listOf(item(1.0, 1), item(3.0, 2), item(5.0, 3), item(7.0, 4)),
            GameType.CRASH,
            minimumTrainingObservations = 2
        )

        requireNotNull(report)
        assertEquals(2, report.trainingObservationCount)
        assertEquals(2, report.evaluatedObservationCount)
        assertEquals(4.0, report.meanAbsoluteError, 0.000001)
        assertEquals(4.0, report.medianAbsoluteError, 0.000001)
    }

    @Test
    fun holdsOutAllObservationsAtSameTimestampTogether() {
        val report = WalkForwardHistoricalBaseline.evaluate(
            listOf(item(2.0, 1), item(4.0, 1), item(3.0, 2), item(9.0, 3)),
            GameType.CRASH,
            minimumTrainingObservations = 2
        )

        requireNotNull(report)
        assertEquals(2, report.trainingObservationCount)
        assertEquals(2, report.evaluatedObservationCount)
        assertEquals(3.0, report.meanAbsoluteError, 0.000001)
    }

    @Test
    fun sortsUnorderedHistoryAndExcludesOtherGameTypes() {
        val report = WalkForwardHistoricalBaseline.evaluate(
            listOf(
                item(100.0, 1, GameType.SPIN),
                item(5.0, 3),
                item(1.0, 1),
                item(3.0, 2)
            ),
            GameType.CRASH,
            minimumTrainingObservations = 2
        )

        requireNotNull(report)
        assertEquals(1, report.evaluatedObservationCount)
        assertEquals(3.0, report.meanAbsoluteError, 0.000001)
    }

    @Test
    fun returnsNullWhenThereIsNotEnoughEarlierHistory() {
        assertNull(
            WalkForwardHistoricalBaseline.evaluate(
                listOf(item(1.0, 1), item(2.0, 2)),
                GameType.CRASH,
                minimumTrainingObservations = 2
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroMinimumTrainingCount() {
        WalkForwardHistoricalBaseline.evaluate(
            listOf(item(1.0, 1)),
            GameType.CRASH,
            minimumTrainingObservations = 0
        )
    }
}
