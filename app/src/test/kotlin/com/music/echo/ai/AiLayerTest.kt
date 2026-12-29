package echo.music.iad1tya.ai

import echo.music.iad1tya.db.ai.AiCacheDao
import echo.music.iad1tya.db.ai.AiCacheEntity
import echo.music.iad1tya.ui.theme.computeAuroraEndpoints
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAiCacheDao : AiCacheDao {
  val map = linkedMapOf<String, AiCacheEntity>()

  override suspend fun get(key: String): AiCacheEntity? = map[key]

  override suspend fun put(entity: AiCacheEntity) {
    map[entity.cacheKey] = entity
  }

  override suspend fun pruneExpired(nowMs: Long) {
    map.entries.removeIf { it.value.expiresAtMs <= nowMs }
  }

  override suspend fun clearKind(kind: String) {
    map.entries.removeIf { it.value.kind == kind }
  }

  override suspend fun clearAll() {
    map.clear()
  }

  override suspend fun countValid(nowMs: Long): Int = map.values.count { it.expiresAtMs > nowMs }
}

private class FakeAiClient(
  private val handler: (AiRuntimeConfig, AiPromptPayload) -> Result<String>,
) : AiClient() {
  var callCount = 0

  override suspend fun complete(config: AiRuntimeConfig, prompt: AiPromptPayload): Result<String> {
    callCount += 1
    return handler(config, prompt)
  }
}

class AiLayerTest {

  @Test
  fun runtimeConfig_tracksByokReadiness() {
    val unconfigured =
      AiRuntimeConfig(
        providerName = "OpenRouter",
        baseUrl = AiEndpointProvider.OPEN_ROUTER.defaultBaseUrl,
        model = "openrouter/free",
        apiKey = "",
      )
    assertFalse(unconfigured.isConfigured)

    val configuredGemini =
      AiRuntimeConfig(
        providerName = "Gemini",
        baseUrl = AiEndpointProvider.GEMINI.defaultBaseUrl,
        model = "gemini-2.5-flash",
        apiKey = "test-placeholder-value",
      )
    assertTrue(configuredGemini.isConfigured)
    assertEquals(AiEndpointProvider.GEMINI, configuredGemini.endpointProvider)

    val deepL =
      AiRuntimeConfig(
        providerName = "DeepL",
        baseUrl = "https://api.deepl.com/v2/translate",
        model = "",
        apiKey = "test-placeholder-value",
      )
    assertFalse(deepL.isConfigured)
  }

  @Test
  fun aiClient_extractsTextFromOpenAiGeminiAndAnthropic() {
    val openAi = """{"choices":[{"message":{"content":"  Hello world  "}}]}"""
    assertEquals("Hello world", AiClient.extractAssistantText(openAi))

    val gemini = """{"candidates":[{"content":{"parts":[{"text":"Gemini "},{"text":"OK"}]}}]}"""
    assertEquals("Gemini OK", AiClient.extractAssistantText(gemini))

    val anthropic = """{"content":[{"text":"Claude reply"}]}"""
    assertEquals("Claude reply", AiClient.extractAssistantText(anthropic))

    assertEquals(null, AiClient.extractAssistantText("{}"))
  }

  @Test
  fun aiClient_stripJsonFenceAndExtractError() {
    val fenced = "```json\n{\"summary\":\"Test\",\"mood\":\"Calm\",\"themes\":[\"Night\"]}\n```"
    assertEquals(
      "{\"summary\":\"Test\",\"mood\":\"Calm\",\"themes\":[\"Night\"]}",
      AiClient.stripJsonFence(fenced),
    )

    val err = """{"error":{"message":"Invalid key"}}"""
    assertEquals("Invalid key", AiClient.extractErrorMessage(err))
  }

  @Test
  fun aiRepository_cachesSongMeaningAndSkipsExpiredEntries() = runTest {
    var clock = 1_000L
    val dao = FakeAiCacheDao()
    val client =
      FakeAiClient { _, _ ->
        Result.success("""{"summary":"About driving at night.","mood":"Moody","themes":["Night"]}""")
      }
    val repo = AiRepository(client = client, cacheDao = dao, nowMs = { clock })
    val cfg =
      AiRuntimeConfig(
        providerName = "OpenRouter",
        baseUrl = AiEndpointProvider.OPEN_ROUTER.defaultBaseUrl,
        model = "openrouter/free",
        apiKey = "test-key",
      )

    // First call hits network & writes cache
    val first = repo.getSongMeaning(cfg, "song1", "Nightcall", "Kavinsky", null)
    assertTrue(first.isSuccess)
    assertEquals(1, client.callCount)
    assertEquals(1, repo.cachedEntryCount())

    // Second call hits Room cache
    val second = repo.getSongMeaning(cfg, "song1", "Nightcall", "Kavinsky", null)
    assertTrue(second.isSuccess)
    assertEquals("Moody", second.getOrNull()?.mood)
    assertEquals(1, client.callCount)

    // Background prefetch blocked under Battery Saver on cache miss
    val prefetch =
      repo.getSongMeaning(
        config = cfg,
        songId = "song2",
        title = "Other",
        artist = "Artist",
        isBackgroundPrefetch = true,
        isPowerSaveMode = true,
      )
    assertTrue(prefetch.isFailure)
    assertEquals(1, client.callCount)

    // Advance beyond TTL -> cache expires and re-fetches
    clock += AiConfig.CACHE_TTL_MEANING_MS + 1L
    val third = repo.getSongMeaning(cfg, "song1", "Nightcall", "Kavinsky", null)
    assertTrue(third.isSuccess)
    assertEquals(2, client.callCount)
  }

  @Test
  fun aiRepository_moodQueueParsesAndCaches() = runTest {
    val dao = FakeAiCacheDao()
    val client =
      FakeAiClient { _, _ ->
        Result.success(
          "```json\n{\"moodLabel\":\"Rainy Drive\",\"queries\":[\"Track A - Artist 1\",\"Track B - Artist 2\"]}\n```",
        )
      }
    val repo = AiRepository(client = client, cacheDao = dao, nowMs = { 5_000L })
    val cfg =
      AiRuntimeConfig(
        providerName = "Gemini",
        baseUrl = AiEndpointProvider.GEMINI.defaultBaseUrl,
        model = "gemini-2.5-flash",
        apiKey = "test-key",
      )

    val res = repo.getMoodQueue(cfg, "rainy midnight", count = 5)
    assertTrue(res.isSuccess)
    assertEquals("Rainy Drive", res.getOrNull()?.moodLabel)
    assertEquals(2, res.getOrNull()?.queries?.size)

    val cached = repo.getMoodQueue(cfg, "RAINY MIDNIGHT", count = 5)
    assertTrue(cached.isSuccess)
    assertEquals(1, client.callCount)
  }

  @Test
  fun aiRepository_testConnectionReportsLatencyAndErrors() = runTest {
    var clock = 100L
    val client =
      FakeAiClient { _, _ ->
        clock += 142L
        Result.success("OK")
      }
    val repo = AiRepository(client = client, cacheDao = null, nowMs = { clock })
    val cfg =
      AiRuntimeConfig(
        providerName = "OpenRouter",
        baseUrl = AiEndpointProvider.OPEN_ROUTER.defaultBaseUrl,
        model = "openrouter/free",
        apiKey = "test-key",
      )
    val ok = repo.testConnection(cfg)
    assertTrue(ok.success)
    assertEquals(142L, ok.latencyMs)
    assertEquals("Connected in 142ms", ok.message)
  }

  @Test
  fun auroraEndpoints_wrapAndStayFinite() {
    val (s0, e0) = computeAuroraEndpoints(0f, 400f, 100f)
    val (s1, e1) = computeAuroraEndpoints(1f, 400f, 100f)
    assertEquals(s0.x, s1.x, 0.01f)
    assertEquals(s0.y, s1.y, 0.01f)
    assertEquals(e0.x, e1.x, 0.01f)
    assertEquals(e0.y, e1.y, 0.01f)
    assertTrue(s0.x.isFinite() && e0.y.isFinite())
  }
}
