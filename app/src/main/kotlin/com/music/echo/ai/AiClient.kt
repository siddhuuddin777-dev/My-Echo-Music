package echo.music.iad1tya.ai

import echo.music.iad1tya.api.OpenRouterService
import echo.music.iad1tya.network.SharedHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Isolated coroutine HTTP client for optional BYOK AI endpoints (OpenRouter, Gemini API, and
 * OpenAI-/Anthropic-compatible URLs). Reuses [SharedHttpClient.base]'s pool and DNS cache with
 * strict 5–8s timeouts so AI calls never stall playback or the UI thread.
 */
open class AiClient(
  private val httpClient: OkHttpClient =
    SharedHttpClient.base
      .newBuilder()
      .connectTimeout(AiConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .readTimeout(AiConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .writeTimeout(AiConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .callTimeout(AiConfig.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .retryOnConnectionFailure(false)
      .build(),
) {
  open suspend fun complete(
    config: AiRuntimeConfig,
    prompt: AiPromptPayload,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) {
        return@withContext Result.failure(
          IllegalStateException("AI API key is not configured."),
        )
      }
      val url = config.baseUrl.trim()
      if (!OpenRouterService.isUrlSafe(url)) {
        return@withContext Result.failure(
          IllegalArgumentException("Invalid or restricted AI endpoint URL."),
        )
      }

      runCatching {
        val request = buildRequest(url, config, prompt)
        httpClient.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val detail = extractErrorMessage(body).ifBlank { "HTTP ${response.code}" }
            throw IOException(detail)
          }
          val text =
            extractAssistantText(body)
              ?: throw IOException("AI response did not include text content.")
          text
        }
      }
    }

  internal fun buildRequest(
    url: String,
    config: AiRuntimeConfig,
    prompt: AiPromptPayload,
  ): Request {
    val isAnthropic =
      url.contains("api.anthropic.com", ignoreCase = true) &&
        url.contains("/messages", ignoreCase = true)
    val isNativeGemini =
      url.contains("generativelanguage.googleapis.com", ignoreCase = true) &&
        url.contains(":generateContent", ignoreCase = true)

    val payload =
      when {
        isNativeGemini -> buildNativeGeminiBody(prompt)
        isAnthropic -> buildAnthropicBody(config.model, prompt)
        else -> buildOpenAiCompatBody(config.model, prompt)
      }

    return Request.Builder()
      .url(url)
      .apply {
        val key = config.apiKey.trim()
        if (key.isNotEmpty()) {
          when {
            isNativeGemini -> addHeader("x-goog-api-key", key)
            isAnthropic -> addHeader("x-api-key", key)
            else -> addHeader("Authorization", "Bearer $key")
          }
        }
        if (isAnthropic) {
          addHeader("anthropic-version", "2023-06-01")
        }
        if (!isAnthropic && !isNativeGemini) {
          addHeader("X-Title", "Music")
        }
      }
      .addHeader("Content-Type", "application/json")
      .post(payload.toRequestBody(JSON_MEDIA_TYPE))
      .build()
  }

  private fun buildOpenAiCompatBody(model: String, prompt: AiPromptPayload): String =
    JsonObject(
        buildMap {
          if (model.isNotBlank()) put("model", kotlinx.serialization.json.JsonPrimitive(model))
          put(
            "messages",
            JsonArray(
              listOf(
                JsonObject(
                  mapOf(
                    "role" to kotlinx.serialization.json.JsonPrimitive("system"),
                    "content" to kotlinx.serialization.json.JsonPrimitive(prompt.system),
                  ),
                ),
                JsonObject(
                  mapOf(
                    "role" to kotlinx.serialization.json.JsonPrimitive("user"),
                    "content" to kotlinx.serialization.json.JsonPrimitive(prompt.user),
                  ),
                ),
              ),
            ),
          )
          put("temperature", kotlinx.serialization.json.JsonPrimitive(prompt.temperature))
          put("max_tokens", kotlinx.serialization.json.JsonPrimitive(prompt.maxTokens))
        },
      )
      .toString()

  private fun buildAnthropicBody(model: String, prompt: AiPromptPayload): String =
    JsonObject(
        buildMap {
          if (model.isNotBlank()) put("model", kotlinx.serialization.json.JsonPrimitive(model))
          put("system", kotlinx.serialization.json.JsonPrimitive(prompt.system))
          put(
            "messages",
            JsonArray(
              listOf(
                JsonObject(
                  mapOf(
                    "role" to kotlinx.serialization.json.JsonPrimitive("user"),
                    "content" to kotlinx.serialization.json.JsonPrimitive(prompt.user),
                  ),
                ),
              ),
            ),
          )
          put("temperature", kotlinx.serialization.json.JsonPrimitive(prompt.temperature))
          put("max_tokens", kotlinx.serialization.json.JsonPrimitive(prompt.maxTokens))
        },
      )
      .toString()

  private fun buildNativeGeminiBody(prompt: AiPromptPayload): String =
    JsonObject(
        mapOf(
          "system_instruction" to
            JsonObject(
              mapOf(
                "parts" to
                  JsonArray(
                    listOf(
                      JsonObject(
                        mapOf("text" to kotlinx.serialization.json.JsonPrimitive(prompt.system)),
                      ),
                    ),
                  ),
              ),
            ),
          "contents" to
            JsonArray(
              listOf(
                JsonObject(
                  mapOf(
                    "role" to kotlinx.serialization.json.JsonPrimitive("user"),
                    "parts" to
                      JsonArray(
                        listOf(
                          JsonObject(
                            mapOf("text" to kotlinx.serialization.json.JsonPrimitive(prompt.user)),
                          ),
                        ),
                      ),
                  ),
                ),
              ),
            ),
          "generationConfig" to
            JsonObject(
              mapOf(
                "temperature" to kotlinx.serialization.json.JsonPrimitive(prompt.temperature),
                "maxOutputTokens" to kotlinx.serialization.json.JsonPrimitive(prompt.maxTokens),
              ),
            ),
        ),
      )
      .toString()

  companion object {
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    internal val safeJson = Json {
      ignoreUnknownKeys = true
      isLenient = true
      coerceInputValues = true
    }

    /** Extracts assistant text across OpenAI-compat, Anthropic, and native Gemini JSON schemas. */
    fun extractAssistantText(responseBody: String): String? =
      runCatching {
          val root = safeJson.parseToJsonElement(responseBody).jsonObject

          // OpenAI-compatible (OpenRouter, Gemini OpenAI endpoint, Groq, etc.)
          root["choices"]
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("message")
            ?.jsonObject
            ?.get("content")
            ?.jsonPrimitive
            ?.content
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { return@runCatching it }

          // Native Gemini generateContent response
          root["candidates"]
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("content")
            ?.jsonObject
            ?.get("parts")
            ?.jsonArray
            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
            ?.joinToString("")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { return@runCatching it }

          // Anthropic Messages response
          root["content"]
            ?.jsonArray
            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
            ?.joinToString("")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        }
        .getOrNull()

    fun extractErrorMessage(responseBody: String): String =
      runCatching {
          val root = safeJson.parseToJsonElement(responseBody).jsonObject
          val err = root["error"]
          when (err) {
            is JsonObject -> err["message"]?.jsonPrimitive?.content.orEmpty()
            else -> err?.jsonPrimitive?.content.orEmpty()
          }
        }
        .getOrDefault("")
        .take(160)

    /** Strips optional markdown ```json fences and isolates the first JSON object block. */
    fun stripJsonFence(raw: String): String {
      val trimmed = raw.trim()
      val withoutFence =
        if (trimmed.startsWith("```")) {
          trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .substringBeforeLast("```")
            .trim()
        } else {
          trimmed
        }
      val start = withoutFence.indexOf('{')
      val end = withoutFence.lastIndexOf('}')
      return if (start >= 0 && end > start) withoutFence.substring(start, end + 1)
      else withoutFence
    }
  }
}
