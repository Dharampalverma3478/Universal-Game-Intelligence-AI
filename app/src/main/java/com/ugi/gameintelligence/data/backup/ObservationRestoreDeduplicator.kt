package com.ugi.gameintelligence.data.backup

import com.ugi.gameintelligence.core.domain.GameObservation

/**
 * Drops exact duplicate observations from an import while preserving the first occurrence.
 * A record is considered identical only when every user-visible/source field matches.
 */
object ObservationRestoreDeduplicator {
    fun onlyNew(
        imported: List<GameObservation>,
        existing: List<GameObservation>
    ): List<GameObservation> {
        val seen = existing.mapTo(mutableSetOf(), ::fingerprint)
        return imported.filter { observation ->
            seen.add(fingerprint(observation))
        }
    }

    private fun fingerprint(observation: GameObservation): Fingerprint =
        Fingerprint(
            gameType = observation.gameType,
            value = observation.value,
            observedAtEpochMillis = observation.observedAtEpochMillis,
            source = observation.source,
            confidence = observation.confidence,
            isVerified = observation.isVerified
        )

    private data class Fingerprint(
        val gameType: com.ugi.gameintelligence.core.domain.GameType,
        val value: Double,
        val observedAtEpochMillis: Long,
        val source: com.ugi.gameintelligence.core.domain.ObservationSource,
        val confidence: Double,
        val isVerified: Boolean
    )
}