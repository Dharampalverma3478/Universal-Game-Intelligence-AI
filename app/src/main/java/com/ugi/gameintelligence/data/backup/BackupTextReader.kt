package com.ugi.gameintelligence.data.backup

import java.io.Reader

/** Reads at most maxChars plus one sentinel character, rejecting oversized backups. */
object BackupTextReader {
    fun readBounded(reader: Reader, maxChars: Int): String {
        require(maxChars in 0 until Int.MAX_VALUE) {
            "Maximum character count must be between 0 and Int.MAX_VALUE - 1."
        }
        val result = StringBuilder(minOf(maxChars, 8_192))
        val buffer = CharArray(minOf(8_192, maxChars + 1))
        while (result.length <= maxChars) {
            val remaining = maxChars + 1 - result.length
            val count = reader.read(buffer, 0, minOf(buffer.size, remaining))
            if (count < 0) break
            result.append(buffer, 0, count)
        }
        require(result.length <= maxChars) { "Backup file is too large." }
        return result.toString()
    }
}