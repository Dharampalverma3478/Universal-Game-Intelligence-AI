package com.ugi.gameintelligence.data.repository

import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.data.local.ObservationDao
import com.ugi.gameintelligence.data.local.ObservationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ObservationRepository {
    suspend fun add(observation: GameObservation): Long
    suspend fun addAll(observations: List<GameObservation>): List<Long>
    fun observeAll(): Flow<List<GameObservation>>
    fun observeByGameType(gameType: GameType): Flow<List<GameObservation>>
    suspend fun delete(id: Long)
    suspend fun count(): Int
}

class RoomObservationRepository(
    private val dao: ObservationDao
) : ObservationRepository {
    override suspend fun add(observation: GameObservation): Long =
        dao.insert(observation.toEntity())

    override suspend fun addAll(observations: List<GameObservation>): List<Long> =
        dao.insertAll(observations.map(GameObservation::toEntity))

    override fun observeAll(): Flow<List<GameObservation>> =
        dao.observeAll().map { entities -> entities.map(ObservationEntity::toDomain) }

    override fun observeByGameType(gameType: GameType): Flow<List<GameObservation>> =
        dao.observeByGameType(gameType.name)
            .map { entities -> entities.map(ObservationEntity::toDomain) }

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun count(): Int = dao.count()
}

private fun GameObservation.toEntity() = ObservationEntity(
    id = id,
    gameType = gameType.name,
    value = value,
    observedAtEpochMillis = observedAtEpochMillis,
    source = source.name,
    confidence = confidence,
    isVerified = isVerified
)

private fun ObservationEntity.toDomain() = GameObservation(
    id = id,
    gameType = GameType.valueOf(gameType),
    value = value,
    observedAtEpochMillis = observedAtEpochMillis,
    source = ObservationSource.valueOf(source),
    confidence = confidence,
    isVerified = isVerified
)
