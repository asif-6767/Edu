package edu.education.eduapp.data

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

@Entity(tableName = "downloaded_pdfs")
data class DownloadedPdfEntity(
    @PrimaryKey val materialKey: String, // "$courseId::$materialId"
    val courseId: String,
    val courseTitle: String,
    val materialId: String,
    val title: String,
    val sourceUrl: String,
    val localPath: String,
    val sizeBytes: Long,
    val downloadedAtMillis: Long
)

@Dao
interface DownloadedPdfDao {
    @Query("SELECT * FROM downloaded_pdfs ORDER BY downloadedAtMillis DESC")
    fun observeAll(): Flow<List<DownloadedPdfEntity>>

    @Query("SELECT * FROM downloaded_pdfs WHERE materialKey = :key LIMIT 1")
    suspend fun getByKey(key: String): DownloadedPdfEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedPdfEntity)

    @Query("DELETE FROM downloaded_pdfs WHERE materialKey = :key")
    suspend fun deleteByKey(key: String)
}

@Database(entities = [DownloadedPdfEntity::class], version = 1, exportSchema = false)
abstract class EduuLocalDatabase : RoomDatabase() {
    abstract fun downloadedPdfDao(): DownloadedPdfDao

    companion object {
        @Volatile
        private var INSTANCE: EduuLocalDatabase? = null

        fun getInstance(context: Context): EduuLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EduuLocalDatabase::class.java,
                    "eduu_local_pdfs.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
