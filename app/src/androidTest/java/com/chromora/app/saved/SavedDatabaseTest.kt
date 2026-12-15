package com.chromora.app.saved

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class SavedDatabaseTest {
    @Test fun favoriteRatingCanBeChangedLater() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, SavedDatabase::class.java).build()
        try {
            val dao = db.favorites()
            dao.insert(FavoriteEntity("abc123", "unknown", null, 0, 0, 1))
            dao.setRating("abc123", "sketchy")
            assertEquals("sketchy", dao.find("abc123")?.purity)
            dao.setRating("abc123", "sfw")
            assertEquals("sfw", dao.find("abc123")?.purity)
        } finally { db.close() }
    }
    @Test fun migrationKeepsFavorites() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-test-${UUID.randomUUID()}.db"
        val old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        old.execSQL("CREATE TABLE IF NOT EXISTS `favorites` (`id` TEXT NOT NULL, `purity` TEXT NOT NULL, `thumbnail` TEXT, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        old.execSQL("INSERT INTO favorites VALUES ('abc123', 'sfw', NULL, 1080, 1920, 42)")
        old.version = 1
        old.close()
        val db = Room.databaseBuilder(context, SavedDatabase::class.java, name).addMigrations(LIBRARY_MIGRATION_1_2, LIBRARY_MIGRATION_2_3).build()
        try { assertEquals("abc123", db.favorites().observeAll().first().single().id) }
        finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun historyIsBoundedAndClearableAndDeletingCollectionKeepsFavorites() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, SavedDatabase::class.java).build()
        try {
            val dao = db.library()
            repeat(35) { dao.recordHistory(SearchHistoryEntity("TEXT:$it", "TEXT", "search $it", it.toLong())) }
            assertEquals(30, dao.history().first().size)
            dao.deleteHistory("TEXT:20")
            assertEquals(29, dao.history().first().size)
            assertTrue(dao.history().first().none { it.id == "TEXT:20" })
            assertTrue(dao.history().first().any { it.id == "TEXT:21" })
            dao.clearHistory()
            assertTrue(dao.history().first().isEmpty())
            val fixture = FavoriteEntity("abc123", "sfw", null, 1, 1, 42)
            db.favorites().insert(fixture)
            dao.createCollection(LocalCollectionEntity("local", "Local", 1, 1))
            dao.createCollection(LocalCollectionEntity("other", "Other", 2, 2))
            dao.reorderCollection("local", -1)
            assertEquals("local", dao.collections().first().first().id)
            dao.insertItem(CollectionItemEntity("local", "abc123", "sfw", null, 1, 1, 1))
            assertEquals(1, dao.collectionItems("local").first().size)
            dao.deleteCollection("local")
            assertTrue(dao.collectionItems("local").first().isEmpty())
            assertEquals(fixture, db.favorites().find("abc123"))
        } finally { db.close() }
    }
    @Test fun favoritesPersistAndToggleById() = runBlocking {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, SavedDatabase::class.java).build()
        try {
            val dao = db.favorites()
            val fixture = FavoriteEntity("abc123", "sketchy", null, 1080, 1920, 42)
            dao.toggle(fixture)
            assertEquals(fixture, dao.observeAll().first().single())
            dao.toggle(fixture.copy(width = 999))
            assertTrue(dao.observeAll().first().isEmpty())
        } finally { db.close() }
    }
}
