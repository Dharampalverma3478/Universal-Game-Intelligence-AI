package com.ugi.gameintelligence

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import com.ugi.gameintelligence.data.local.ObservationEntity
import com.ugi.gameintelligence.data.local.UgiDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UgiDatabaseInstrumentedTest {
    private lateinit var database: UgiDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, UgiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertObserveAndDeleteObservation() = runBlocking {
        val dao = database.observationDao()
        val id = dao.insert(
            ObservationEntity(
                gameType = "CRASH",
                value = 2.5,
                observedAtEpochMillis = 100L,
                source = "MANUAL",
                confidence = 1.0,
                isVerified = true
            )
        )

        val inserted = dao.observeAll().first()
        assertEquals(1, inserted.size)
        assertEquals(id, inserted.single().id)
        assertEquals(2.5, inserted.single().value, 0.0)

        dao.deleteById(id)
        assertTrue(dao.observeAll().first().isEmpty())
        assertEquals(0, dao.count())
    }

    @Test
    fun observationsAreOrderedNewestFirst() = runBlocking {
        val dao = database.observationDao()
        dao.insert(entity(value = 1.2, timestamp = 100L))
        dao.insert(entity(value = 2.4, timestamp = 300L))
        dao.insert(entity(value = 1.8, timestamp = 200L))

        val ordered = dao.observeAll().first()
        assertEquals(listOf(300L, 200L, 100L), ordered.map { it.observedAtEpochMillis })
    }

    @Test
    fun gameTypeQueryReturnsOnlyMatchingObservations() = runBlocking {
        val dao = database.observationDao()
        dao.insert(entity(value = 2.0, timestamp = 100L))
        dao.insert(
            ObservationEntity(
                gameType = "CRASH",
                value = 3.5,
                observedAtEpochMillis = 200L,
                source = "SCREEN_OCR",
                confidence = 0.8,
                isVerified = true
            )
        )

        val spin = dao.observeByGameType("SPIN").first()
        val crash = dao.observeByGameType("CRASH").first()
        assertEquals(1, spin.size)
        assertEquals(2.0, spin.single().value, 0.0)
        assertEquals(1, crash.size)
        assertEquals(3.5, crash.single().value, 0.0)
    }

    @Test
    fun observationsSurviveDatabaseReopen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "ugi-persistence-instrumented-test"
        context.deleteDatabase(databaseName)

        val firstOpen = Room.databaseBuilder(context, UgiDatabase::class.java, databaseName).build()
        try {
            runBlocking {
                firstOpen.observationDao().insert(entity(value = 4.2, timestamp = 500L))
            }
        } finally {
            firstOpen.close()
        }

        val secondOpen = Room.databaseBuilder(context, UgiDatabase::class.java, databaseName).build()
        try {
            val restored = runBlocking { secondOpen.observationDao().observeAll().first() }
            assertEquals(1, restored.size)
            assertEquals(4.2, restored.single().value, 0.0)
            assertEquals(500L, restored.single().observedAtEpochMillis)
        } finally {
            secondOpen.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun entity(value: Double, timestamp: Long) = ObservationEntity(
        gameType = "SPIN",
        value = value,
        observedAtEpochMillis = timestamp,
        source = "MANUAL",
        confidence = 1.0,
        isVerified = true
    )
}
