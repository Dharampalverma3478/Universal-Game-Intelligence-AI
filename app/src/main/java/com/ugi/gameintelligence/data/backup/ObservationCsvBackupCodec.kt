package com.ugi.gameintelligence.data.backup

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource

/**
 * Versioned CSV backup format. Database IDs are exported for reference but intentionally
 * regenerated on restore so an import cannot overwrite existing local rows.
 */
object ObservationCsvBackupCodec {
    private const val MAX_RECORDS = 10_000
    private const val MAX_BACKUP_CHARS = 5_000_000
    private val header = listOf(
        "ugi_observations_v1",
        "id",
        "gameType",
        "value",
        "observedAtEpochMillis",
        "source",
        "confidence",
        "isVerified"
    )

    fun encode(observations: List<GameObservation>): String {
        require(observations.size <= MAX_RECORDS) { "Backup cannot contain more than 10,000 records." }
        return buildString {
        append(header.joinToString(","))
        append('\n')
        observations.forEach { observation ->
            val fields = listOf(
                observation.id.toString(),
                observation.gameType.name,
                observation.value.toString(),
                observation.observedAtEpochMillis.toString(),
                observation.source.name,
                observation.confidence.toString(),
                observation.isVerified.toString()
            )
            append(fields.joinToString(",") { escape(it) })
            append('\n')
        }
        }
    }

    fun decode(csv: String): List<GameObservation> {
        require(csv.length <= MAX_BACKUP_CHARS) { "Backup file is too large." }
        val rows = parseRows(csv)
        require(rows.size <= MAX_RECORDS + 1) { "Backup contains too many rows." }
        require(rows.isNotEmpty() && rows.first() == header) {
            "Unsupported or invalid UGI backup header."
        }
        return rows.drop(1)
            .filterNot { row -> row.size == 1 && row[0].isBlank() }
            .mapIndexed { index, row ->
                require(row.size == 7) { "Invalid backup row ${index + 2}: expected 7 fields." }
                val id = row[0].toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid record ID in row ${index + 2}.")
                require(id >= 0L) { "Invalid record ID in row ${index + 2}." }
                val gameType = runCatching { GameType.valueOf(row[1]) }
                    .getOrElse { throw IllegalArgumentException("Invalid game type in row ${index + 2}.") }
                val value = row[2].toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid value in row ${index + 2}.")
                val timestamp = row[3].toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid timestamp in row ${index + 2}.")
                val source = runCatching { ObservationSource.valueOf(row[4]) }
                    .getOrElse { throw IllegalArgumentException("Invalid source in row ${index + 2}.") }
                val confidence = row[5].toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid confidence in row ${index + 2}.")
                val verified = row[6].toBooleanStrictOrNull()
                    ?: throw IllegalArgumentException("Invalid verification flag in row ${index + 2}.")
                GameObservation(
                    id = 0L,
                    gameType = gameType,
                    value = value,
                    observedAtEpochMillis = timestamp,
                    source = source,
                    confidence = confidence,
                    isVerified = verified
                )
            }
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    private fun parseRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var afterQuote = false
        var index = 0

        while (index < input.length) {
            val char = input[index]
            if (inQuotes) {
                when {
                    char == '"' && index + 1 < input.length && input[index + 1] == '"' -> {
                        field.append('"')
                        index++
                    }
                    char == '"' -> {
                        inQuotes = false
                        afterQuote = true
                    }
                    else -> field.append(char)
                }
            } else {
                when {
                    char == ',' -> {
                        row += field.toString()
                        field.setLength(0)
                        afterQuote = false
                    }
                    char == '\n' || char == '\r' -> {
                        if (char == '\r' && index + 1 < input.length && input[index + 1] == '\n') index++
                        row += field.toString()
                        field.setLength(0)
                        rows += row
                        row = mutableListOf()
                        afterQuote = false
                    }
                    char == '"' && field.isEmpty() && !afterQuote -> inQuotes = true
                    afterQuote && !char.isWhitespace() ->
                        throw IllegalArgumentException("Unexpected character after quoted CSV field.")
                    else -> field.append(char)
                }
            }
            index++
        }
        require(!inQuotes) { "Unclosed quoted CSV field." }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            rows += row
        }
        return rows
    }
}
