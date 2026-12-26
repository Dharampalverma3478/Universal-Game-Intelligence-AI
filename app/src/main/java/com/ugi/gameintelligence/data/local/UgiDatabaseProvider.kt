package com.ugi.gameintelligence.data.local

import android.content.Context
import androidx.room.Room

object UgiDatabaseProvider {
    @Volatile
    private var instance: UgiDatabase? = null

    fun get(context: Context): UgiDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                UgiDatabase::class.java,
                "ugi-observations.db"
            ).build().also { instance = it }
        }
}
