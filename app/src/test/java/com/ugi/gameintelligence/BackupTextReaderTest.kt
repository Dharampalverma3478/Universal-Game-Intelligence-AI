package com.ugi.gameintelligence

import com.ugi.gameintelligence.data.backup.BackupTextReader
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTextReaderTest {
    @Test
    fun acceptsTextExactlyAtLimit() {
        assertEquals("12345", BackupTextReader.readBounded(StringReader("12345"), 5))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTextOneCharacterOverLimit() {
        BackupTextReader.readBounded(StringReader("123456"), 5)
    }

    @Test
    fun acceptsEmptyTextWhenLimitIsZero() {
        assertEquals("", BackupTextReader.readBounded(StringReader(""), 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAnyTextWhenLimitIsZero() {
        BackupTextReader.readBounded(StringReader("x"), 0)
    }

    @Test
    fun readsAcrossMultipleBufferChunks() {
        val text = "a".repeat(20_000)
        assertEquals(text, BackupTextReader.readBounded(StringReader(text), 20_000))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeLimit() {
        BackupTextReader.readBounded(StringReader(""), -1)
    }
}