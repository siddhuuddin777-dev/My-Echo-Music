package echo.music.iad1tya.ai

import android.content.Context
import androidx.compose.runtime.Immutable
import echo.music.iad1tya.db.ai.AiCacheDao
import echo.music.iad1tya.db.ai.AiCacheDatabase
import echo.music.iad1tya.db.ai.AiCacheEntity
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Immutable
@Serializable
data class SongMeaningResult(
  val summary: String = "",
  val mood: String = "",
  val themes: List<String> = emptyList(),
)

@Immutable
@Serializable
data class MoodQueueResult(
  val moodLabel: String = "",
  val queries: List<String> = emptyList(),
)

@Serializable
data class CachedTranslationPayload(
  val lines: List<String> = emptyList(),
)

@Immutable
data class AiConnectionTestResult(
  val success: Boolean,
  val latencyMs: Long,
  val message: String,
)

/**
 * Decoupled repository coordinating [AiClient] requests and Room DB caching (`ai_cache.db`).
 * All network and database operations execute on [Dispatchers.IO].
 */
class AiRepository(
  private val client: AiClient = AiClient(),
  private val cacheDao: AiCacheDao? = null,
  private val nowMs: () -> Long = System::currentTimeMillis,
) {
  suspend fun testConnection(config: AiRuntimeConfig): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = nowMs()
      val result = client.complete(config, AiPrompts.connectionTest())
      val elapsed = (nowMs() - startedAt).coerceAtLeast(0L)
      result.fold(
        onSuccess = {
          AiConnectionTestResult(
            success = true,
            latencyMs = elapsed,
            message = "Connected in ${elapsed}ms",
          )
        },
        onFailure = { err ->
          AiConnectionTestResult(
            success = false,
            latencyMs = elapsed,
            message = err.message?.take(120) ?: "Connection failed",
          )
        },
      )
    }

  suspend fun getSongMeaning(
    config: AiRuntimeConfig,
    songId: String,
    title: String,
    artist: String,
    album: String? = null,
    isBackgroundPrefetch: Boolean = false,
    isPowerSaveMode: Boolean = false,
  ): Result<SongMeaningResult> =
    withContext(Dispatchers.IO) {
      val key =
        buildCacheKey(
          kind = KIND_MEANING,
          parts = listOf(songId.ifBlank { "$title|$artist" }, config.targetLanguage),
        )
      readCached<SongMeaningResult>(key)?.let { return@withContext Result.success(it) }

      if (isBackgroundPrefetch && isPowerSaveMode) {
        return@withContext Result.failure(
          IllegalStateException("Background AI prefetch paused during Battery Saver."),
        )
      }
      if (!config.isConfigured) {
        return@withContext Result.failure(IllegalStateException("AI API key is not configured."))
      }

      val prompt = AiPrompts.songMeaning(title, artist, album, config.targetLanguage)
      client.complete(config, prompt).mapCatching { raw ->
        val parsed =
          AiClient.safeJson.decodeFromString<SongMeaningResult>(AiClient.stripJsonFence(raw))
        val clean =
          parsed.copy(
            summary = parsed.summary.trim(),
            mood = parsed.mood.trim(),
            themes = parsed.themes.map { it.trim() }.filter { it.isNotBlank() }.take(5),
          )
        if (clean.summary.isBlank()) {
          throw IllegalStateException("AI returned an empty song meaning.")
        }
        writeCached(key, KIND_MEANING, AiClient.safeJson.encodeToString(clean), AiConfig.CACHE_TTL_MEANING_MS)
        clean
      }
    }

  suspend fun getMoodQueue(
    config: AiRuntimeConfig,
    query: String,
    seedArtists: List<String> = emptyList(),
    count: Int = 8,
    isPowerSaveMode: Boolean = false,
    isBackgroundPrefetch: Boolean = false,
  ): Result<MoodQueueResult> =
    withContext(Dispatchers.IO) {
      val normalized = query.trim().lowercase()
      if (normalized.isBlank()) {
        return@withContext Result.failure(IllegalArgumentException("Enter a mood or vibe first."))
      }
      val key = buildCacheKey(KIND_VIBE_QUEUE, listOf(normalized, count.toString()))
      readCached<MoodQueueResult>(key)?.let { return@withContext Result.success(it) }

      if (isBackgroundPrefetch && isPowerSaveMode) {
        return@withContext Result.failure(
          IllegalStateException("Background AI prefetch paused during Battery Saver."),
        )
      }
      if (!config.isConfigured) {
        return@withContext Result.failure(IllegalStateException("AI API key is not configured."))
      }

      client.complete(config, AiPrompts.moodQueue(query, seedArtists, count)).mapCatching { raw ->
        val parsed =
          AiClient.safeJson.decodeFromString<MoodQueueResult>(AiClient.stripJsonFence(raw))
        val clean =
          MoodQueueResult(
            moodLabel = parsed.moodLabel.trim().ifBlank { "Smart Vibe Queue" },
            queries = parsed.queries.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(15),
          )
        if (clean.queries.isEmpty()) {
          throw IllegalStateException("AI did not return any tracks for that vibe.")
        }
        writeCached(
          key,
          KIND_VIBE_QUEUE,
          AiClient.safeJson.encodeToString(clean),
          AiConfig.CACHE_TTL_VIBE_QUEUE_MS,
        )
        clean
      }
    }

  suspend fun translateLines(
    config: AiRuntimeConfig,
    songId: String,
    lines: List<String>,
  ): Result<List<String>> =
    withContext(Dispatchers.IO) {
      if (lines.isEmpty()) return@withContext Result.success(emptyList())
      val key =
        buildCacheKey(
          kind = KIND_TRANSLATION,
          parts = listOf(songId, config.targetLanguage, config.translateMode, lines.size.toString()),
        )
      readCached<CachedTranslationPayload>(key)
        ?.lines
        ?.takeIf { it.size == lines.size }
        ?.let { return@withContext Result.success(it) }

      if (!config.isConfigured) {
        return@withContext Result.failure(IllegalStateException("AI API key is not configured."))
      }

      client
        .complete(config, AiPrompts.translateLines(lines, config.targetLanguage, config.translateMode))
        .mapCatching { raw ->
          val parsed =
            AiClient.safeJson.decodeFromString<CachedTranslationPayload>(
              AiClient.stripJsonFence(raw),
            )
          if (parsed.lines.isEmpty()) {
            throw IllegalStateException("AI returned empty translation lines.")
          }
          writeCached(
            key,
            KIND_TRANSLATION,
            AiClient.safeJson.encodeToString(parsed),
            AiConfig.CACHE_TTL_TRANSLATION_MS,
          )
          parsed.lines
        }
    }

  suspend fun clearCache() =
    withContext(Dispatchers.IO) {
      runCatching { cacheDao?.clearAll() }
    }

  suspend fun pruneExpiredCache() =
    withContext(Dispatchers.IO) {
      runCatching { cacheDao?.pruneExpired(nowMs()) }
    }

  suspend fun cachedEntryCount(): Int =
    withContext(Dispatchers.IO) {
      runCatching { cacheDao?.countValid(nowMs()) ?: 0 }.getOrDefault(0)
    }

  private suspend inline fun <reified T> readCached(key: String): T? =
    runCatching {
        val dao = cacheDao ?: return@runCatching null
        val entry = dao.get(key) ?: return@runCatching null
        if (entry.expiresAtMs <= nowMs()) {
          return@runCatching null
        }
        AiClient.safeJson.decodeFromString<T>(entry.payloadJson)
      }
      .getOrNull()

  private suspend fun writeCached(key: String, kind: String, json: String, ttlMs: Long) {
    runCatching {
      val now = nowMs()
      cacheDao?.put(
        AiCacheEntity(
          cacheKey = key,
          kind = kind,
          payloadJson = json,
          createdAtMs = now,
          expiresAtMs = now + ttlMs,
        ),
      )
      cacheDao?.pruneExpired(now)
    }
  }

  companion object {
    const val KIND_MEANING = "meaning"
    const val KIND_TRANSLATION = "translation"
    const val KIND_VIBE_QUEUE = "vibe_queue"

    @Volatile private var sharedInstance: AiRepository? = null

    fun getInstance(context: Context): AiRepository =
      sharedInstance
        ?: synchronized(this) {
          sharedInstance
            ?: AiRepository(
                client = AiClient(),
                cacheDao = AiCacheDatabase.getInstance(context.applicationContext).aiCacheDao(),
              )
              .also { sharedInstance = it }
        }

    internal fun buildCacheKey(kind: String, parts: List<String>): String {
      val joined = parts.joinToString("\u001F") { it.trim().lowercase() }
      val digest = MessageDigest.getInstance("SHA-256").digest(joined.toByteArray(Charsets.UTF_8))
      val hex = digest.take(12).joinToString("") { "%02x".format(it) }
      return "$kind:$hex"
    }
  }
}
