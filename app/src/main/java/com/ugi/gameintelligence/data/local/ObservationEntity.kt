package com.ugi.gameintelligence.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "game_observations",
    indices = [
        Index(value = ["gameType", "observedAtEpochMillis"]),
        Index(value = ["observedAtEpochMillis"])
    ]
)
data class ObservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val value: Double,
    val observedAtEpochMillis: Long,
    val source: String,
    val confidence: Double,
    val isVerified: Boolean
)
