package com.ugi.gameintelligence.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ObservationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class UgiDatabase : RoomDatabase() {
    abstract fun observationDao(): ObservationDao
}
