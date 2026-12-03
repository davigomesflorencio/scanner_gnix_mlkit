package com.davi.dev.scannermlkit.data.repository

import androidx.room.Room
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.data.local.AppDatabase
import com.davi.dev.scannermlkit.domain.model.Feature
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomUsageRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(app(), AppDatabase::class.java).allowMainThreadQueries().build()
    private val repository = RoomUsageRepository(db.usageDao())

    @After
    fun close() = db.close()

    @Test
    fun startsWithAllTheFreeUses() = runBlocking {
        assertEquals(Feature.WATERMARK.freeUses, repository.remaining(Feature.WATERMARK).first())
        assertTrue(repository.canUse(Feature.WATERMARK))
    }

    @Test
    fun eachUseSpendsOneAndTheLimitBlocks() = runBlocking {
        val limit = Feature.SIGNATURE.freeUses
        repeat(limit) { repository.registerUse(Feature.SIGNATURE) }
        assertEquals(0, repository.remaining(Feature.SIGNATURE).first())
        assertFalse(repository.canUse(Feature.SIGNATURE))
    }

    @Test
    fun remainingNeverGoesBelowZero() = runBlocking {
        repeat(Feature.WATERMARK.freeUses + 3) { repository.registerUse(Feature.WATERMARK) }
        assertEquals(0, repository.remaining(Feature.WATERMARK).first())
    }

    @Test
    fun theFeaturesAreCountedSeparately() = runBlocking {
        repeat(Feature.WATERMARK.freeUses) { repository.registerUse(Feature.WATERMARK) }
        assertFalse(repository.canUse(Feature.WATERMARK))
        assertTrue(repository.canUse(Feature.SIGNATURE))
        assertEquals(Feature.SIGNATURE.freeUses, repository.remaining(Feature.SIGNATURE).first())
    }

    @Test
    fun theCountSurvivesReopeningTheDatabase() = runBlocking {
        val file = app().getDatabasePath("usage-test.db")
        fun open() = Room.databaseBuilder(app(), AppDatabase::class.java, file.name).allowMainThreadQueries().build()
        val first = open()
        RoomUsageRepository(first.usageDao()).registerUse(Feature.WATERMARK)
        first.close()
        val second = open()
        assertEquals(Feature.WATERMARK.freeUses - 1, RoomUsageRepository(second.usageDao()).remaining(Feature.WATERMARK).first())
        second.close()
    }
}
