package com.arca.app.core.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "files")
data class FileEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val providerFileId: String,
    val name: String,
    val isFolder: Boolean,
    val category: String,
    val sizeBytes: Long,
    val virtualPath: String,
    val isStarred: Boolean = false,
    val isTrashed: Boolean = false,
    val isEncrypted: Boolean = false,
    val trashedAt: Long = 0L,
    val modifiedAt: Long
)

@Entity(tableName = "transfers")
data class TransferEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val name: String,
    val direction: String,
    val state: String,
    val bytesDone: Long,
    val bytesTotal: Long,
    val error: String? = null,
    val updatedAt: Long
)

data class CategoryTotal(val category: String, val cnt: Int, val bytes: Long)

@Dao
interface FileDao {
    @Query("SELECT * FROM files WHERE isTrashed = 0 AND virtualPath = :path ORDER BY isFolder DESC, name")
    fun inPath(path: String): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isTrashed = 0 ORDER BY modifiedAt DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isTrashed = 0 AND category = :cat ORDER BY modifiedAt DESC")
    fun byCategory(cat: String): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isTrashed = 0 AND isStarred = 1 ORDER BY name")
    fun starred(): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isEncrypted = 1 AND isTrashed = 0 ORDER BY name")
    fun vaultFiles(): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    fun trashed(): Flow<List<FileEntity>>

    @Query("SELECT category AS category, COUNT(*) AS cnt, SUM(sizeBytes) AS bytes FROM files WHERE isTrashed = 0 AND isFolder = 0 GROUP BY category")
    fun categoryTotals(): Flow<List<CategoryTotal>>

    @Query("SELECT * FROM files WHERE isTrashed = 0 AND name LIKE '%' || :q || '%' ORDER BY isFolder DESC, name")
    fun search(q: String): Flow<List<FileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(items: List<FileEntity>)

    @Query("UPDATE files SET isStarred = :starred WHERE id = :id")
    suspend fun setStar(id: String, starred: Boolean)

    @Query("UPDATE files SET isTrashed = 1, trashedAt = :now WHERE id = :id")
    suspend fun trash(id: String, now: Long)

    @Query("UPDATE files SET isTrashed = 0, trashedAt = 0 WHERE id = :id")
    suspend fun restore(id: String)

    @Query("SELECT * FROM files WHERE isTrashed = 1 AND trashedAt > 0 AND trashedAt < :cutoff")
    suspend fun expiredTrash(cutoff: Long): List<FileEntity>

    @Query("DELETE FROM files WHERE id = :id")
    suspend fun purge(id: String)

    @Query("DELETE FROM files WHERE providerId = :providerId AND isTrashed = 0")
    suspend fun clearProvider(providerId: String)
}

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfers ORDER BY updatedAt DESC LIMIT 100")
    fun all(): Flow<List<TransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(t: TransferEntity)

    @Query("DELETE FROM transfers WHERE state IN ('DONE', 'FAILED')")
    suspend fun clearFinished()
}

@Database(entities = [FileEntity::class, TransferEntity::class], version = 2, exportSchema = false)
abstract class ArcaDatabase : RoomDatabase() {
    abstract fun fileDao(): FileDao
    abstract fun transferDao(): TransferDao

    companion object {
        @Volatile private var INSTANCE: ArcaDatabase? = null
        fun get(context: Context): ArcaDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext, ArcaDatabase::class.java, "arca.db"
            ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}