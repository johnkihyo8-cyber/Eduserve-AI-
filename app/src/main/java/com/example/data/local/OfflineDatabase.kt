package com.example.data.local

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

@Entity(tableName = "offline_resources")
data class OfflineResourceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val topic: String,
    val formLevel: String,
    val language: String,
    val contentType: String,
    val accessTier: String,
    val bodyContent: String,
    val authorName: String,
    val downloadedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_exams")
data class OfflineExamEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val formLevel: String,
    val language: String,
    val durationMinutes: Long,
    val accessTier: String,
    val questionsJson: String,
    val cachedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val actionType: String, // "PROGRESS" | "EXAM_ATTEMPT" | "CONTENT_REQUEST"
    val payloadJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface OfflineDao {
    @Query("SELECT * FROM offline_resources ORDER BY downloadedAtMs DESC")
    fun observeResources(): Flow<List<OfflineResourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveResource(item: OfflineResourceEntity)

    @Query("DELETE FROM offline_resources WHERE id = :id")
    suspend fun deleteResource(id: String)

    @Query("SELECT * FROM offline_exams ORDER BY cachedAtMs DESC")
    fun observeExams(): Flow<List<OfflineExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveExam(exam: OfflineExamEntity)

    @Query("SELECT * FROM pending_sync ORDER BY createdAtMs ASC")
    fun observePendingSync(): Flow<List<PendingSyncEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSync(item: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE localId = :localId")
    suspend fun deletePendingSync(localId: Long)

    @Query("SELECT * FROM pending_sync ORDER BY createdAtMs ASC")
    suspend fun getAllPendingSync(): List<PendingSyncEntity>
}

@Database(
    entities = [OfflineResourceEntity::class, OfflineExamEntity::class, PendingSyncEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EduServeOfflineDatabase : RoomDatabase() {
    abstract fun offlineDao(): OfflineDao

    companion object {
        @Volatile
        private var instance: EduServeOfflineDatabase? = null

        fun get(context: Context): EduServeOfflineDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EduServeOfflineDatabase::class.java,
                    "eduserve_offline.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
    }
}
