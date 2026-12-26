package com.ugi.gameintelligence

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.data.backup.ObservationCsvBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservationCsvBackupCodecTest {
    private fun observation(
        id: Long = 8L,
        gameType: GameType = GameType.CRASH,
        value: Double = 2.25,
        time: Long = 1234L,
        source: ObservationSource = ObservationSource.SCREEN_OCR,
        confidence: Double = 0.85,
        verified: Boolean = true
    ) = GameObservation(
        id = id,
        gameType = gameType,
        value = value,
        observedAtEpochMillis = time,
        source = source,
        confidence = confidence,
        isVerified = verified
    )

    @Test
    fun roundTripsAllObservationFieldsAndResetsDatabaseIds() {
        val restored = ObservationCsvBackupCodec.decode(
            ObservationCsvBackupCodec.encode(
                listOf(observation(), observation(id = 9, gameType = GameType.SPIN, value = 12.0))
            )
        )

        assertEquals(2, restored.size)
        assertEquals(0L, restored[0].id)
        assertEquals(GameType.CRASH, restored[0].gameType)
        assertEquals(2.25, restored[0].value, 0.0)
        assertEquals(ObservationSource.SCREEN_OCR, restored[0].source)
        assertTrue(restored[0].isVerified)
        assertEquals(GameType.SPIN, restored[1].gameType)
    }

    @Test
    fun acceptsWindowsLineEndingsAndTrailingNewline() {
        val csv = ObservationCsvBackupCodec.encode(listOf(observation())).replace("\n", "\r\n")
        assertEquals(1, ObservationCsvBackupCodec.decode(csv).size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBackupsOverRecordLimit() {
        ObservationCsvBackupCodec.encode(List(10_001) { observation() })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBackupsOverCharacterLimit() {
        ObservationCsvBackupCodec.decode("x".repeat(ObservationCsvBackupCodec.MAX_BACKUP_CHARS + 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownBackupVersion() {
        ObservationCsvBackupCodec.decode("ugi_observations_v2,id,gameType,value,observedAtEpochMillis,source,confidence,isVerified\n")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedRows() {
        ObservationCsvBackupCodec.decode("ugi_observations_v1,id,gameType,value,observedAtEpochMillis,source,confidence,isVerified\n1,CRASH,not-a-number,1,MANUAL,1.0,true\n")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnclosedCsvQuote() {
        ObservationCsvBackupCodec.decode("ugi_observations_v1,id,gameType,value,observedAtEpochMillis,source,confidence,isVerified\n1,CRASH,\"2.5,1,MANUAL,1.0,true")
    }
}
