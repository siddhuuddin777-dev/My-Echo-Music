package echo.music.iad1tya.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import echo.music.iad1tya.api.KiloPreset
import echo.music.iad1tya.constants.AiProviderKey
import echo.music.iad1tya.constants.DeeplApiKey
import echo.music.iad1tya.constants.OpenRouterApiKey
import echo.music.iad1tya.constants.OpenRouterBaseUrlKey
import echo.music.iad1tya.constants.OpenRouterModelKey
import echo.music.iad1tya.constants.TranslateLanguageKey
import echo.music.iad1tya.constants.TranslateModeKey
import echo.music.iad1tya.utils.dataStore
import echo.music.iad1tya.utils.get
import echo.music.iad1tya.utils.rememberPreference
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/** Primary BYOK AI endpoints with curated defaults for the decoupled AI layer. */
enum class AiEndpointProvider(
  val id: String,
  val displayName: String,
  val defaultBaseUrl: String,
  val defaultModel: String,
  val defaultModels: List<String>,
) {
  OPEN_ROUTER(
    id = "OpenRouter",
    displayName = "OpenRouter",
    defaultBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
    defaultModel = "openrouter/free",
    defaultModels =
      listOf(
        "openrouter/free",
        "google/gemini-2.5-flash",
        "x-ai/grok-4.1-fast",
        "deepseek/deepseek-v3.1-terminus:exacto",
        "openai/gpt-4o-mini",
        "google/gemini-3-flash-preview",
      ),
  ),
  GEMINI(
    id = "Gemini",
    displayName = "Gemini API",
    defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
    defaultModel = "gemini-2.5-flash",
    defaultModels =
      listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-2.5-pro",
        "gemini-2.0-flash",
        "gemini-1.5-flash",
      ),
  );

  companion object {
    fun fromId(id: String): AiEndpointProvider? =
      entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
  }
}

/** Immutable snapshot of the active AI configuration passed into [AiClient] and [AiRepository]. */
@Immutable
data class AiRuntimeConfig(
  val providerName: String,
  val baseUrl: String,
  val model: String,
  val apiKey: String,
  val targetLanguage: String = "en",
  val translateMode: String = "Literal",
) {
  val isDeepL: Boolean
    get() = providerName.equals("DeepL", ignoreCase = true)

  val requiresApiKey: Boolean
    get() = KiloPreset.requiresApiKey(providerName)

  val isConfigured: Boolean
    get() = !isDeepL && (!requiresApiKey || apiKey.isNotBlank()) && baseUrl.isNotBlank()

  val endpointProvider: AiEndpointProvider?
    get() = AiEndpointProvider.fromId(providerName)
}

/** Shared defaults and helper methods for resolving [AiRuntimeConfig]. */
object AiConfig {
  const val CONNECT_TIMEOUT_SECONDS = 5L
  const val READ_TIMEOUT_SECONDS = 8L
  const val WRITE_TIMEOUT_SECONDS = 5L
  const val CALL_TIMEOUT_SECONDS = 8L

  const val CACHE_TTL_MEANING_MS = 7L * 24L * 60L * 60L * 1000L
  const val CACHE_TTL_TRANSLATION_MS = 30L * 24L * 60L * 60L * 1000L
  const val CACHE_TTL_VIBE_QUEUE_MS = 6L * 60L * 60L * 1000L

  fun defaultBaseUrlFor(provider: String): String =
    when {
      provider.equals(AiEndpointProvider.GEMINI.id, ignoreCase = true) ->
        AiEndpointProvider.GEMINI.defaultBaseUrl
      provider.equals(KiloPreset.NAME, ignoreCase = true) -> KiloPreset.CHAT_COMPLETIONS_URL
      else -> AiEndpointProvider.OPEN_ROUTER.defaultBaseUrl
    }

  fun defaultModelFor(provider: String): String =
    when {
      provider.equals(AiEndpointProvider.GEMINI.id, ignoreCase = true) ->
        AiEndpointProvider.GEMINI.defaultModel
      provider.equals(KiloPreset.NAME, ignoreCase = true) -> KiloPreset.MODELS.firstOrNull().orEmpty()
      else -> AiEndpointProvider.OPEN_ROUTER.defaultModel
    }

  fun resolveFromDataStore(context: Context): AiRuntimeConfig {
    val provider = context.dataStore.get(AiProviderKey, AiEndpointProvider.OPEN_ROUTER.id)
    val baseUrl =
      context.dataStore
        .get(OpenRouterBaseUrlKey, defaultBaseUrlFor(provider))
        .ifBlank { defaultBaseUrlFor(provider) }
    val model =
      context.dataStore
        .get(OpenRouterModelKey, defaultModelFor(provider))
        .ifBlank { defaultModelFor(provider) }
    val legacyKey =
      if (provider.equals("DeepL", ignoreCase = true)) {
        context.dataStore.get(DeeplApiKey, "")
      } else {
        context.dataStore.get(OpenRouterApiKey, "")
      }
    val apiKey =
      if (!KiloPreset.requiresApiKey(provider)) ""
      else SecureAiKeyStore.loadOrMigrate(context, provider, legacyKey)
    val language = context.dataStore.get(TranslateLanguageKey, "en")
    val mode = context.dataStore.get(TranslateModeKey, "Literal")
    return AiRuntimeConfig(
      providerName = provider,
      baseUrl = baseUrl,
      model = model,
      apiKey = apiKey,
      targetLanguage = language,
      translateMode = mode,
    )
  }
}

/**
 * Encrypts BYOK API keys locally using Android Keystore AES-256-GCM inside a private
 * SharedPreferences file. Zero external dependencies, zero hardcoded keys, never logs secret values.
 */
object SecureAiKeyStore {
  private const val TAG = "SecureAiKeyStore"
  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val KEY_ALIAS = "music_ai_byok_aes_v1"
  private const val PREFS_NAME = "music_ai_secure_prefs"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_TAG_BITS = 128
  private const val IV_SEPARATOR = ":"

  private val _keyVersion = MutableStateFlow(0)
  val keyVersion: StateFlow<Int> = _keyVersion.asStateFlow()

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun prefKeyFor(provider: String): String =
    "enc_key_${provider.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_")}"

  private fun getOrCreateSecretKey(): SecretKey? =
    runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return@runCatching existing

        val generator =
          KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec =
          KeyGenParameterSpec.Builder(
              KEY_ALIAS,
              KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        generator.generateKey()
      }
      .onFailure { Timber.tag(TAG).w(it, "Android Keystore unavailable for AI key encryption") }
      .getOrNull()

  fun saveKey(context: Context, provider: String, apiKey: String) {
    val trimmed = apiKey.trim()
    val editor = prefs(context).edit()
    val keyName = prefKeyFor(provider)
    if (trimmed.isEmpty()) {
      editor.remove(keyName).apply()
      _keyVersion.value += 1
      return
    }
    val secretKey = getOrCreateSecretKey()
    if (secretKey == null) {
      Timber.tag(TAG).w("Refusing to store plaintext AI key without Keystore")
      return
    }
    runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ciphertext =
          Base64.encodeToString(
            cipher.doFinal(trimmed.toByteArray(StandardCharsets.UTF_8)),
            Base64.NO_WRAP,
          )
        editor.putString(keyName, "$iv$IV_SEPARATOR$ciphertext").apply()
        _keyVersion.value += 1
      }
      .onFailure { Timber.tag(TAG).w(it, "Failed to encrypt AI key") }
  }

  fun loadKey(context: Context, provider: String): String {
    val stored = prefs(context).getString(prefKeyFor(provider), null) ?: return ""
    val parts = stored.split(IV_SEPARATOR, limit = 2)
    if (parts.size != 2) return ""
    val secretKey = getOrCreateSecretKey() ?: return ""
    return runCatching {
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8).trim()
      }
      .onFailure { Timber.tag(TAG).w(it, "Failed to decrypt AI key") }
      .getOrDefault("")
  }

  fun clearKey(context: Context, provider: String) {
    prefs(context).edit().remove(prefKeyFor(provider)).apply()
    _keyVersion.value += 1
  }

  /**
   * Reads the encrypted key for [provider]; if absent and a legacy DataStore key exists, encrypts
   * and saves it into Keystore-backed storage seamlessly so existing users keep working.
   */
  fun loadOrMigrate(context: Context, provider: String, legacyKey: String): String {
    val encrypted = loadKey(context, provider)
    if (encrypted.isNotBlank()) return encrypted
    val legacyTrimmed = legacyKey.trim()
    if (legacyTrimmed.isNotBlank()) {
      saveKey(context, provider, legacyTrimmed)
      return loadKey(context, provider).ifBlank { legacyTrimmed }
    }
    return ""
  }

  /**
   * Resolves the active API key for [provider], preferring Keystore-encrypted storage and falling
   * back to [legacyKey] during seamless upgrades from pre-Build #15 installs.
   */
  fun resolveKey(context: Context, provider: String, legacyKey: String = ""): String {
    if (!KiloPreset.requiresApiKey(provider)) return ""
    val encrypted = loadKey(context, provider)
    if (encrypted.isNotBlank()) return encrypted
    return legacyKey.trim()
  }
}

/** Reactive helper telling UI surfaces whether the optional AI layer is ready to show triggers. */
@Composable
fun rememberAiRuntimeConfig(): AiRuntimeConfig {
  val context = LocalContext.current
  val keyVersion by SecureAiKeyStore.keyVersion.collectAsState()
  val provider by rememberPreference(AiProviderKey, AiEndpointProvider.OPEN_ROUTER.id)
  val baseUrl by
    rememberPreference(OpenRouterBaseUrlKey, AiEndpointProvider.OPEN_ROUTER.defaultBaseUrl)
  val model by rememberPreference(OpenRouterModelKey, AiEndpointProvider.OPEN_ROUTER.defaultModel)
  val legacyKey by rememberPreference(OpenRouterApiKey, "")
  val deeplKey by rememberPreference(DeeplApiKey, "")
  val targetLanguage by rememberPreference(TranslateLanguageKey, "en")
  val translateMode by rememberPreference(TranslateModeKey, "Literal")

  return remember(provider, baseUrl, model, legacyKey, deeplKey, targetLanguage, translateMode, keyVersion) {
    val resolvedKey =
      when {
        !KiloPreset.requiresApiKey(provider) -> ""
        provider.equals("DeepL", ignoreCase = true) ->
          SecureAiKeyStore.loadOrMigrate(context, "DeepL", deeplKey)
        else -> SecureAiKeyStore.loadOrMigrate(context, provider, legacyKey)
      }
    AiRuntimeConfig(
      providerName = provider,
      baseUrl = baseUrl.ifBlank { AiConfig.defaultBaseUrlFor(provider) },
      model = model.ifBlank { AiConfig.defaultModelFor(provider) },
      apiKey = resolvedKey,
      targetLanguage = targetLanguage,
      translateMode = translateMode,
    )
  }
}
