package echo.music.iad1tya.db.ai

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

/**
 * Cached response entry for optional AI features (song meanings, lyric translations, mood queues).
 * Stored in a standalone database (`ai_cache.db`) so primary library data in `song.db` is never
 * touched or migrated by AI updates.
 */
@Entity(tableName = "ai_cache")
data class AiCacheEntity(
  @PrimaryKey val cacheKey: String,
  val kind: String,
  val payloadJson: String,
  val createdAtMs: Long,
  val expiresAtMs: Long,
)

@Dao
interface AiCacheDao {
  @Query("SELECT * FROM ai_cache WHERE cacheKey = :key LIMIT 1")
  suspend fun get(key: String): AiCacheEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun put(entity: AiCacheEntity)

  @Query("DELETE FROM ai_cache WHERE expiresAtMs <= :nowMs")
  suspend fun pruneExpired(nowMs: Long)

  @Query("DELETE FROM ai_cache WHERE kind = :kind")
  suspend fun clearKind(kind: String)

  @Query("DELETE FROM ai_cache")
  suspend fun clearAll()

  @Query("SELECT COUNT(*) FROM ai_cache WHERE expiresAtMs > :nowMs")
  suspend fun countValid(nowMs: Long): Int
}

@Database(
  entities = [AiCacheEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class AiCacheDatabase : RoomDatabase() {
  abstract fun aiCacheDao(): AiCacheDao

  companion object {
    const val DB_NAME = "ai_cache.db"

    @Volatile private var instance: AiCacheDatabase? = null

    fun getInstance(context: Context): AiCacheDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AiCacheDatabase::class.java,
                DB_NAME,
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
  }
}
