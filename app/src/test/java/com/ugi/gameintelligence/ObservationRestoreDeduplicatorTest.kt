package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.data.backup.ObservationRestoreDeduplicator
import org.junit.Assert.assertEquals
import org.junit.Test

class ObservationRestoreDeduplicatorTest {
    private fun observation(
        value: Double = 2.5,
        timestamp: Long = 100L,
        source: ObservationSource = ObservationSource.MANUAL,
        confidence: Double = 1.0,
        verified: Boolean = true,
        gameType: GameType = GameType.CRASH,
        id: Long = 0L
    ) = GameObservation(
        gameType = gameType,
        value = value,
        observedAtEpochMillis = timestamp,
        source = source,
        confidence = confidence,
        isVerified = verified,
        id = id
    )

    @Test
    fun skipsExactMatchesAlreadyInLocalHistory() {
        val existing = listOf(observation(id = 41L))
        val imported = listOf(observation(id = 0L), observation(value = 3.0))

        val result = ObservationRestoreDeduplicator.onlyNew(imported, existing)

        assertEquals(listOf(3.0), result.map { it.value })
    }

    @Test
    fun skipsRepeatedRowsInsideSameBackup() {
        val imported = listOf(observation(), observation(), observation(timestamp = 101L))

        val result = ObservationRestoreDeduplicator.onlyNew(imported, emptyList())

        assertEquals(listOf(100L, 101L), result.map { it.observedAtEpochMillis })
    }

    @Test
    fun preservesRecordsWhenAnyFingerprintFieldDiffers() {
        val existing = listOf(observation())
        val imported = listOf(
            observation(source = ObservationSource.SCREEN_OCR),
            observation(confidence = 0.8),
            observation(verified = false),
            observation(gameType = GameType.SPIN),
            observation(timestamp = 101L)
        )

        val result = ObservationRestoreDeduplicator.onlyNew(imported, existing)

        assertEquals(5, result.size)
    }

    @Test
    fun preservesFirstImportedIdAndOrderForNewRows() {
        val imported = listOf(observation(value = 4.0, id = 12L), observation(value = 4.0, id = 13L))

        val result = ObservationRestoreDeduplicator.onlyNew(imported, emptyList())

        assertEquals(1, result.size)
        assertEquals(12L, result.single().id)
    }
}