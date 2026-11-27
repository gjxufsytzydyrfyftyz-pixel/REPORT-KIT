package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sandbox_media")
data class SandboxMediaEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val mediaType: String, // "VIDEO" or "IMAGE"
    val filePath: String,
    val thumbnailPath: String?,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val importedAtMillis: Long,
    val expiresAtMillis: Long,
    val isEdited: Boolean = false,
    val sourceParentId: String? = null,
    val compressionSummary: String? = null
)

@Entity(tableName = "report_bundles")
data class ReportBundleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val reporterName: String,
    val offenderName: String,
    val reasonsCsv: String,
    val matchInfo: String,
    val notes: String,
    val mediaIdsCsv: String,
    val summaryFilePath: String,
    val totalSizeBytes: Long,
    val createdAtMillis: Long,
    val expiresAtMillis: Long
)

@Dao
interface SandboxMediaDao {
    @Query("SELECT * FROM sandbox_media ORDER BY importedAtMillis DESC")
    fun observeAllMedia(): Flow<List<SandboxMediaEntity>>

    @Query("SELECT * FROM sandbox_media ORDER BY importedAtMillis ASC")
    suspend fun getAllMediaOldestFirst(): List<SandboxMediaEntity>

    @Query("SELECT * FROM sandbox_media WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SandboxMediaEntity?

    @Query("SELECT * FROM sandbox_media WHERE expiresAtMillis <= :nowMillis")
    suspend fun getExpiredMedia(nowMillis: Long): List<SandboxMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(item: SandboxMediaEntity)

    @Query("DELETE FROM sandbox_media WHERE id = :id")
    suspend fun deleteMediaById(id: String)

    @Query("DELETE FROM sandbox_media")
    suspend fun deleteAllMedia()
}

@Dao
interface ReportBundleDao {
    @Query("SELECT * FROM report_bundles ORDER BY createdAtMillis DESC")
    fun observeAllBundles(): Flow<List<ReportBundleEntity>>

    @Query("SELECT * FROM report_bundles WHERE expiresAtMillis <= :nowMillis")
    suspend fun getExpiredBundles(nowMillis: Long): List<ReportBundleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBundle(bundle: ReportBundleEntity)

    @Query("DELETE FROM report_bundles WHERE id = :id")
    suspend fun deleteBundleById(id: String)

    @Query("DELETE FROM report_bundles")
    suspend fun deleteAllBundles()
}

@Database(
    entities = [SandboxMediaEntity::class, ReportBundleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SandboxDatabase : RoomDatabase() {
    abstract fun mediaDao(): SandboxMediaDao
    abstract fun bundleDao(): ReportBundleDao

    companion object {
        @Volatile
        private var instance: SandboxDatabase? = null

        fun getInstance(context: Context): SandboxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SandboxDatabase::class.java,
                    "reportkit_sandbox.db"
                ).build().also { instance = it }
            }
        }
    }
}
