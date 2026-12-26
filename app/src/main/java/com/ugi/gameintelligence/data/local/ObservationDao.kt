package com.ugi.gameintelligence.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ObservationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(observation: ObservationEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(observations: List<ObservationEntity>): List<Long>

    @Query("SELECT * FROM game_observations ORDER BY observedAtEpochMillis DESC")
    fun observeAll(): Flow<List<ObservationEntity>>

    @Query("SELECT * FROM game_observations WHERE gameType = :gameType ORDER BY observedAtEpochMillis DESC")
    fun observeByGameType(gameType: String): Flow<List<ObservationEntity>>

    @Query("DELETE FROM game_observations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM game_observations")
    suspend fun count(): Int
}
