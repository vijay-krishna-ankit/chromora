package com.chromora.app.saved

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val id: String, val purity: String, val thumbnail: String?,
    val width: Int, val height: Int, val addedAt: Long)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(@PrimaryKey val id: String, val mode: String, val input: String, val createdAt: Long)

@Entity(tableName = "cached_home")
data class CachedHomeEntity(@PrimaryKey val id: String, val filterKey: String, val thumbnail: String?, val width: Int, val height: Int, val position: Int)

@Entity(tableName = "local_collections")
data class LocalCollectionEntity(@PrimaryKey val id: String, val name: String, val createdAt: Long, val updatedAt: Long)

@Entity(tableName = "collection_items", primaryKeys = ["collectionId", "wallpaperId"],
    foreignKeys = [ForeignKey(entity = LocalCollectionEntity::class, parentColumns = ["id"], childColumns = ["collectionId"], onDelete = ForeignKey.CASCADE)])
data class CollectionItemEntity(val collectionId: String, val wallpaperId: String, val purity: String, val thumbnail: String?, val width: Int, val height: Int, val addedAt: Long)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC, id ASC") fun observeAll(): Flow<List<FavoriteEntity>>
    @Query("SELECT * FROM favorites WHERE id = :id LIMIT 1") suspend fun find(id: String): FavoriteEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(item: FavoriteEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIfAbsent(item: FavoriteEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<FavoriteEntity>)
    @Query("DELETE FROM favorites WHERE id = :id") suspend fun delete(id: String)
    @Query("UPDATE favorites SET purity = :purity WHERE id = :id") suspend fun setRating(id: String, purity: String)
    @Transaction suspend fun toggle(item: FavoriteEntity) { if (find(item.id) == null) insert(item) else delete(item.id) }
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM search_history ORDER BY createdAt DESC LIMIT 30") fun history(): Flow<List<SearchHistoryEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertHistory(item: SearchHistoryEntity)
    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY createdAt DESC LIMIT 30)") suspend fun trimHistory()
    @Transaction suspend fun recordHistory(item: SearchHistoryEntity) { insertHistory(item); trimHistory() }
    @Query("DELETE FROM search_history WHERE id = :id") suspend fun deleteHistory(id: String)
    @Query("DELETE FROM search_history") suspend fun clearHistory()
    @Query("SELECT * FROM cached_home WHERE filterKey=:key ORDER BY position ASC") suspend fun cachedHome(key: String): List<CachedHomeEntity>
    @Query("DELETE FROM cached_home") suspend fun clearCachedHome()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCachedHome(items: List<CachedHomeEntity>)
    @Transaction suspend fun replaceCachedHome(items: List<CachedHomeEntity>) { clearCachedHome(); insertCachedHome(items) }
    @Query("SELECT * FROM local_collections ORDER BY updatedAt DESC, name COLLATE NOCASE ASC") fun collections(): Flow<List<LocalCollectionEntity>>
    @Query("SELECT * FROM local_collections ORDER BY updatedAt DESC, name COLLATE NOCASE ASC") suspend fun collectionSnapshot(): List<LocalCollectionEntity>
    @Insert suspend fun createCollection(item: LocalCollectionEntity)
    @Query("UPDATE local_collections SET name=:name, updatedAt=:time WHERE id=:id") suspend fun renameCollection(id: String, name: String, time: Long)
    @Query("DELETE FROM local_collections WHERE id=:id") suspend fun deleteCollection(id: String)
    @Query("UPDATE local_collections SET updatedAt=:time WHERE id=:id") suspend fun setCollectionOrder(id: String, time: Long)
    @Transaction suspend fun reorderCollection(id: String, delta: Int) {
        val current = collectionSnapshot().toMutableList()
        val from = current.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in current.indices) return
        val item = current.removeAt(from)
        current.add(to, item)
        val base = System.currentTimeMillis()
        current.forEachIndexed { index, collection -> setCollectionOrder(collection.id, base - index) }
    }
    @Query("SELECT * FROM collection_items WHERE collectionId=:id ORDER BY addedAt DESC") fun collectionItems(id: String): Flow<List<CollectionItemEntity>>
    @Query("SELECT * FROM collection_items WHERE collectionId=:id AND wallpaperId=:wallpaperId LIMIT 1") suspend fun findItem(id: String, wallpaperId: String): CollectionItemEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertItem(item: CollectionItemEntity)
    @Query("DELETE FROM collection_items WHERE collectionId=:id AND wallpaperId=:wallpaperId") suspend fun deleteItem(id: String, wallpaperId: String)
    @Transaction suspend fun toggleItem(item: CollectionItemEntity) { if (findItem(item.collectionId, item.wallpaperId) == null) insertItem(item) else deleteItem(item.collectionId, item.wallpaperId) }
}

@Database(entities = [FavoriteEntity::class, SearchHistoryEntity::class, LocalCollectionEntity::class, CollectionItemEntity::class, CachedHomeEntity::class], version = 3, exportSchema = false)
abstract class SavedDatabase : RoomDatabase() { abstract fun favorites(): FavoriteDao; abstract fun library(): LibraryDao }

internal val LIBRARY_MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `search_history` (`id` TEXT NOT NULL, `mode` TEXT NOT NULL, `input` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `local_collections` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `collection_items` (`collectionId` TEXT NOT NULL, `wallpaperId` TEXT NOT NULL, `purity` TEXT NOT NULL, `thumbnail` TEXT, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`collectionId`, `wallpaperId`), FOREIGN KEY(`collectionId`) REFERENCES `local_collections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
    }
}
internal val LIBRARY_MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `cached_home` (`id` TEXT NOT NULL, `filterKey` TEXT NOT NULL, `thumbnail` TEXT, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`))")
    }
}

@Singleton
class SavedRepository @Inject constructor(@ApplicationContext context: Context) {
    private val db = Room.databaseBuilder(context, SavedDatabase::class.java, "chromora-saved.db").addMigrations(LIBRARY_MIGRATION_1_2, LIBRARY_MIGRATION_2_3).build()
    private val historyLock = Mutex()
    private val homeCacheLock = Mutex()
    val favorites: Flow<List<Wallpaper>> = db.favorites().observeAll().map { items -> items.map {
        Wallpaper(it.id, Purity.fromApi(it.purity), it.thumbnail, it.width, it.height)
    } }
    suspend fun toggle(item: Wallpaper) = db.favorites().toggle(FavoriteEntity(item.id, item.purity.name.lowercase(), item.thumbnail, item.width, item.height, System.currentTimeMillis()))
    suspend fun add(item: Wallpaper) = db.favorites().insertIfAbsent(FavoriteEntity(item.id, item.purity.name.lowercase(), item.thumbnail, item.width, item.height, System.currentTimeMillis()))
    suspend fun setFavoriteRating(id: String, purity: Purity) { require(purity != Purity.UNKNOWN); db.favorites().setRating(id, purity.name.lowercase()) }
    suspend fun favoriteSnapshot(): List<Wallpaper> = favorites.first()
    suspend fun importFavorites(items: List<Wallpaper>) {
        db.favorites().insertAll(items.map { FavoriteEntity(it.id, it.purity.name.lowercase(), it.thumbnail, it.width, it.height, System.currentTimeMillis()) })
    }
    val history = db.library().history()
    suspend fun recordHistory(mode: String, input: String) {
        val value = input.trim()
        if (value.isNotBlank() && value.length <= 256) historyLock.withLock { db.library().recordHistory(SearchHistoryEntity("$mode:${value.lowercase()}", mode, value, System.currentTimeMillis())) }
    }
    suspend fun deleteHistory(id: String) = historyLock.withLock { db.library().deleteHistory(id) }
    suspend fun clearHistory() = historyLock.withLock { db.library().clearHistory() }
    suspend fun cacheHome(key: String, items: List<Wallpaper>, replace: Boolean = true) = homeCacheLock.withLock {
        val safeItems = items.filter { it.purity == Purity.SFW }
        val prior = if (replace) emptyList() else db.library().cachedHome(key)
        val merged = LinkedHashMap<String, CachedHomeEntity>()
        prior.forEach { merged[it.id] = it }
        safeItems.forEach { merged[it.id] = CachedHomeEntity(it.id, key, it.thumbnail, it.width, it.height, merged.size) }
        db.library().replaceCachedHome(merged.values.take(60).mapIndexed { index, item -> item.copy(position = index) })
    }
    suspend fun cachedHome(key: String): List<Wallpaper> = db.library().cachedHome(key).map { Wallpaper(it.id, Purity.SFW, it.thumbnail, it.width, it.height) }
    val collections = db.library().collections()
    fun collectionItems(id: String): Flow<List<Wallpaper>> = db.library().collectionItems(id).map { rows -> rows.map { Wallpaper(it.wallpaperId, Purity.fromApi(it.purity), it.thumbnail, it.width, it.height) } }
    suspend fun createCollection(name: String) { val now = System.currentTimeMillis(); db.library().createCollection(LocalCollectionEntity(java.util.UUID.randomUUID().toString(), name.trim(), now, now)) }
    suspend fun renameCollection(id: String, name: String) = db.library().renameCollection(id, name.trim(), System.currentTimeMillis())
    suspend fun deleteCollection(id: String) = db.library().deleteCollection(id)
    suspend fun reorderCollection(id: String, delta: Int) = db.library().reorderCollection(id, delta)
    suspend fun toggleCollectionItem(id: String, item: Wallpaper) = db.library().toggleItem(CollectionItemEntity(id, item.id, item.purity.name.lowercase(), item.thumbnail, item.width, item.height, System.currentTimeMillis()))
    suspend fun addCollectionItem(id: String, item: Wallpaper) = db.library().insertItem(CollectionItemEntity(id, item.id, item.purity.name.lowercase(), item.thumbnail, item.width, item.height, System.currentTimeMillis()))
    suspend fun removeCollectionItem(id: String, wallpaperId: String) = db.library().deleteItem(id, wallpaperId)
}
