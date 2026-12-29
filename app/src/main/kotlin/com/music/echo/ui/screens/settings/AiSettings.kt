package echo.music.iad1tya.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.R
import echo.music.iad1tya.ai.AiEndpointProvider
import echo.music.iad1tya.ai.AiRepository
import echo.music.iad1tya.ai.AiRuntimeConfig
import echo.music.iad1tya.ai.SecureAiKeyStore
import echo.music.iad1tya.api.AimlApiPreset
import echo.music.iad1tya.api.DeepLService
import echo.music.iad1tya.api.KiloPreset
import echo.music.iad1tya.api.OpenRouterService
import echo.music.iad1tya.constants.AiProviderKey
import echo.music.iad1tya.constants.AiRecommendationsKey
import echo.music.iad1tya.constants.AutoTranslateKey
import echo.music.iad1tya.constants.DeeplApiKey
import echo.music.iad1tya.constants.DeeplFormalityKey
import echo.music.iad1tya.constants.LanguageCodeToName
import echo.music.iad1tya.constants.OpenRouterApiKey
import echo.music.iad1tya.constants.OpenRouterBaseUrlKey
import echo.music.iad1tya.constants.OpenRouterModelKey
import echo.music.iad1tya.constants.TranslateLanguageKey
import echo.music.iad1tya.constants.TranslateModeKey
import echo.music.iad1tya.lyrics.LyricsTranslationHelper
import echo.music.iad1tya.ui.component.EchoSwitch
import echo.music.iad1tya.ui.component.EnumDialog
import echo.music.iad1tya.ui.component.Material3SettingsGroup
import echo.music.iad1tya.ui.component.Material3SettingsItem
import echo.music.iad1tya.ui.component.TextFieldDialog
import echo.music.iad1tya.ui.component.pressDepth
import echo.music.iad1tya.ui.theme.AiSparkleIcon
import echo.music.iad1tya.ui.theme.AiTransitionContent
import echo.music.iad1tya.ui.theme.AiVisualTokens
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import echo.music.iad1tya.ui.theme.MotionTokens
import echo.music.iad1tya.ui.theme.aiGlowBorder
import echo.music.iad1tya.ui.theme.luminousGlassSurface
import echo.music.iad1tya.utils.rememberPreference
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettings(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val scrollState = androidx.compose.foundation.rememberScrollState()
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f

  var aiProvider by rememberPreference(AiProviderKey, "OpenRouter")
  var legacyOpenRouterApiKey by rememberPreference(OpenRouterApiKey, "")
  var openRouterBaseUrl by
    rememberPreference(OpenRouterBaseUrlKey, "https://openrouter.ai/api/v1/chat/completions")
  var openRouterModel by rememberPreference(OpenRouterModelKey, "openrouter/free")
  var translateLanguage by rememberPreference(TranslateLanguageKey, "en")
  var translateMode by rememberPreference(TranslateModeKey, "Literal")
  var autoTranslate by rememberPreference(AutoTranslateKey, false)
  var aiRecommendations by rememberPreference(AiRecommendationsKey, false)
  var createFromTasteDaily by
    rememberPreference(echo.music.iad1tya.constants.CreateFromTasteDailyKey, false)
  var legacyDeeplApiKey by rememberPreference(DeeplApiKey, "")
  var deeplFormality by rememberPreference(DeeplFormalityKey, "default")

  val keyVersion by SecureAiKeyStore.keyVersion.collectAsState()
  val openRouterApiKey =
    remember(aiProvider, legacyOpenRouterApiKey, keyVersion) {
      if (aiProvider == "DeepL") ""
      else SecureAiKeyStore.loadOrMigrate(context, aiProvider, legacyOpenRouterApiKey)
    }
  val deeplApiKey =
    remember(legacyDeeplApiKey, keyVersion) {
      SecureAiKeyStore.loadOrMigrate(context, "DeepL", legacyDeeplApiKey)
    }
  val isByokActive =
    !KiloPreset.requiresApiKey(aiProvider) ||
      (if (aiProvider == "DeepL") deeplApiKey.isNotBlank() else openRouterApiKey.isNotBlank())

  val coroutineScope = rememberCoroutineScope()
  var isTesting by rememberSaveable { mutableStateOf(false) }
  var testStatusMessage by rememberSaveable { mutableStateOf<String?>(null) }
  var testIsSuccess by rememberSaveable { mutableStateOf(false) }
  var cachedEntriesCount by remember { mutableIntStateOf(0) }
  var cacheRefreshTick by remember { mutableIntStateOf(0) }

  LaunchedEffect(cacheRefreshTick) {
    cachedEntriesCount = AiRepository.getInstance(context).cachedEntryCount()
  }

  val aiProviders =
    mapOf(
      KiloPreset.NAME to KiloPreset.CHAT_COMPLETIONS_URL,
      "OpenRouter" to "https://openrouter.ai/api/v1/chat/completions",
      "OpenAI" to "https://api.openai.com/v1/chat/completions",
      "API Route" to "https://global.api-route.com/v1/chat/completions",
      AimlApiPreset.NAME to AimlApiPreset.CHAT_COMPLETIONS_URL,
      "Perplexity" to "https://api.perplexity.ai/chat/completions",
      "Claude" to "https://api.anthropic.com/v1/messages",
      "Gemini" to "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
      "XAi" to "https://api.x.ai/v1/chat/completions",
      "Mistral" to "https://api.mistral.ai/v1/chat/completions",
      "Nvidia" to "https://integrate.api.nvidia.com/v1/chat/completions",
      "OrcaRouter" to "https://api.orcarouter.ai/v1/chat/completions",
      "Groq" to "https://api.groq.com/openai/v1/chat/completions",
      "Opper" to "https://api.opper.ai/v3/compat/chat/completions",
      "Puter" to "https://api.puter.com/puterai/openai/v1/chat/completions",
      "DeepL" to "https://api.deepl.com/v2/translate",
      "Custom" to "",
    )

  val providerHelpText =
    mapOf(
      KiloPreset.NAME to stringResource(R.string.ai_provider_kilo_help),
      "OpenRouter" to stringResource(R.string.ai_provider_openrouter_help),
      "OpenAI" to stringResource(R.string.ai_provider_openai_help),
      "API Route" to stringResource(R.string.ai_provider_api_route_help),
      AimlApiPreset.NAME to stringResource(R.string.ai_provider_aimlapi_help),
      "Perplexity" to stringResource(R.string.ai_provider_perplexity_help),
      "Claude" to stringResource(R.string.ai_provider_claude_help),
      "Gemini" to stringResource(R.string.ai_provider_gemini_help),
      "XAi" to stringResource(R.string.ai_provider_xai_help),
      "Mistral" to stringResource(R.string.ai_provider_mistral_help),
      "Nvidia" to stringResource(R.string.ai_provider_nvidia_help),
      "OrcaRouter" to stringResource(R.string.ai_provider_orcarouter_help),
      "Groq" to stringResource(R.string.ai_provider_groq_help),
      "Opper" to stringResource(R.string.ai_provider_opper_help),
      "Puter" to stringResource(R.string.ai_provider_puter_help),
      "DeepL" to stringResource(R.string.ai_provider_deepl_help),
      "Custom" to "",
    )

  val modelsByProvider =
    mapOf(
      KiloPreset.NAME to KiloPreset.MODELS,
      "OpenRouter" to
        listOf(
          "openrouter/free",
          "google/gemini-2.5-flash",
          "x-ai/grok-4.1-fast",
          "deepseek/deepseek-v3.1-terminus:exacto",
          "openai/gpt-4o-mini",
          "google/gemini-3-flash-preview",
        ),
      "OpenAI" to listOf("gpt-4o-mini", "gpt-4o", "gpt-4-turbo"),
      "API Route" to listOf("claude-fable-5-1"),
      AimlApiPreset.NAME to AimlApiPreset.MODELS,
      "Claude" to
        listOf("claude-3-5-haiku-latest", "claude-3-5-sonnet-latest", "claude-3-opus-latest"),
      "Gemini" to
        listOf(
          "gemini-2.5-flash-lite",
          "gemini-2.5-flash",
          "gemini-2.5-pro",
          "gemini-2.0-flash",
          "gemini-1.5-flash",
          "gemini-3.5-flash",
          "gemini-3-flash",
          "gemini-3.1-flash-lite",
          "gemini-3.1-pro",
        ),
      "Perplexity" to listOf("sonar", "sonar-pro", "sonar-reasoning"),
      "XAi" to listOf("grok-4-1-fast", "grok-vision-beta"),
      "Mistral" to
        listOf(
          "mistral-large-latest",
          "mistral-medium-latest",
          "mistral-small-latest",
          "mistral-tiny-latest",
        ),
      "Nvidia" to
        listOf(
          "meta/llama-3.1-405b-instruct",
          "meta/llama-3.1-70b-instruct",
          "meta/llama-3.1-8b-instruct",
          "nvidia/nemotron-4-340b-instruct",
          "mistralai/mixtral-8x22b-instruct-v0.1",
        ),
      "OrcaRouter" to
        listOf(
          "meta-llama/llama-3.2-3b-instruct",
          "openai/gpt-4o-mini",
          "anthropic/claude-3-5-haiku",
          "google/gemini-2.5-flash",
        ),
      "Groq" to
        listOf(
          "llama-3.3-70b-versatile",
          "llama-3.1-8b-instant",
          "openai/gpt-oss-120b",
          "openai/gpt-oss-20b",
          "moonshotai/kimi-k2-instruct",
          "qwen/qwen3-32b",
          "gemma2-9b-it",
        ),
      "Opper" to
        listOf(
          "gpt-5.4-mini",
          "claude-sonnet-4-6",
          "gemini-3.8-flash",
          "deepseek-v4-pro",
          "mistral-large-2512",
        ),
      "Puter" to
        listOf(
          "gpt-4o-mini",
          "claude-3-5-sonnet-latest",
          "meta-llama/Meta-Llama-3.1-70B-Instruct-Turbo",
        ),
      "DeepL" to listOf(),
      "Custom" to listOf(),
    )

  val commonModels = modelsByProvider[aiProvider] ?: listOf()

  var showProviderDialog by rememberSaveable { mutableStateOf(false) }
  var showProviderHelpDialog by rememberSaveable { mutableStateOf(false) }
  var showTranslateModeDialog by rememberSaveable { mutableStateOf(false) }
  var showTranslateModeHelpDialog by rememberSaveable { mutableStateOf(false) }
  var showApiHelpDialog by rememberSaveable { mutableStateOf(false) }
  var showRefreshDialog by rememberSaveable { mutableStateOf(false) }
  var showTasteGenerationDialog by rememberSaveable { mutableStateOf(false) }
  var showLogsDialog by rememberSaveable { mutableStateOf(false) }

  var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
  var showApiKeyDialog by rememberSaveable { mutableStateOf(false) }
  var showDeeplApiKeyDialog by rememberSaveable { mutableStateOf(false) }
  var showDeeplFormalityDialog by rememberSaveable { mutableStateOf(false) }
  var showBaseUrlDialog by rememberSaveable { mutableStateOf(false) }
  var showModelDialog by rememberSaveable { mutableStateOf(false) }
  var showCustomModelInput by rememberSaveable { mutableStateOf(false) }

  if (showProviderHelpDialog) {
    AlertDialog(
      onDismissRequest = { showProviderHelpDialog = false },
      confirmButton = {
        TextButton(onClick = { showProviderHelpDialog = false }) {
          Text(stringResource(android.R.string.ok))
        }
      },
      icon = { Icon(painterResource(R.drawable.info), null) },
      title = { Text(stringResource(R.string.ai_provider_help)) },
      text = {
        Column {
          providerHelpText.forEach { (provider, help) ->
            if (help.isNotEmpty()) {
              Text(
                text = "$provider: $help",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 4.dp),
              )
            }
          }
        }
      },
    )
  }

  if (showTranslateModeHelpDialog) {
    AlertDialog(
      onDismissRequest = { showTranslateModeHelpDialog = false },
      confirmButton = {
        TextButton(onClick = { showTranslateModeHelpDialog = false }) {
          Text(stringResource(android.R.string.ok))
        }
      },
      icon = { Icon(painterResource(R.drawable.info), null) },
      title = { Text(stringResource(R.string.ai_translation_mode)) },
      text = {
        Column {
          Text(
            text = "${stringResource(R.string.ai_translation_literal)}:",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp),
          )
          Text(
            text = stringResource(R.string.ai_translation_literal_desc),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 12.dp),
          )

          Text(
            text = "${stringResource(R.string.ai_translation_transcribed)}:",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = stringResource(R.string.ai_translation_transcribed_desc),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      },
    )
  }

  if (showProviderDialog) {
    EnumDialog(
      onDismiss = { showProviderDialog = false },
      onSelect = {
        aiProvider = it
        if (it != "Custom" && it != "DeepL") {
          openRouterBaseUrl = aiProviders[it] ?: ""
        }

        val modelsForProvider = modelsByProvider[it] ?: listOf()
        if (it != "Custom") {
          openRouterModel =
            if (modelsForProvider.isNotEmpty()) {
              modelsForProvider[0]
            } else {
              ""
            }
        }
        showProviderDialog = false
      },
      title = stringResource(R.string.ai_provider),
      current = aiProvider,
      values = aiProviders.keys.toList(),
      valueText = {
        if (it == KiloPreset.NAME) "$it (${stringResource(R.string.ai_no_api_key_required)})"
        else it
      },
    )
  }

  if (showTranslateModeDialog) {
    EnumDialog(
      onDismiss = { showTranslateModeDialog = false },
      onSelect = {
        translateMode = it
        showTranslateModeDialog = false
      },
      title = stringResource(R.string.ai_translation_mode),
      current = translateMode,
      values = listOf("Literal", "Transcribed"),
      valueText = {
        when (it) {
          "Literal" -> stringResource(R.string.ai_translation_literal)
          "Transcribed" -> stringResource(R.string.ai_translation_transcribed)
          else -> it
        }
      },
    )
  }

  if (showLanguageDialog) {
    EnumDialog(
      onDismiss = { showLanguageDialog = false },
      onSelect = {
        translateLanguage = it
        showLanguageDialog = false
      },
      title = stringResource(R.string.ai_target_language),
      current = translateLanguage,
      values = LanguageCodeToName.keys.sortedBy { LanguageCodeToName[it] },
      valueText = { LanguageCodeToName[it] ?: it },
    )
  }

  if (showApiKeyDialog) {
    TextFieldDialog(
      title = { Text(stringResource(R.string.ai_api_key)) },
      icon = { Icon(painterResource(R.drawable.key), null) },
      initialTextFieldValue = TextFieldValue(text = openRouterApiKey),
      isInputValid = { true },
      onReset =
        if (openRouterApiKey.isNotEmpty()) {
          {
            SecureAiKeyStore.clearKey(context, aiProvider)
            legacyOpenRouterApiKey = ""
            LyricsTranslationHelper.cancelTranslation()
            LyricsTranslationHelper.resetStatus()
          }
        } else null,
      resetText = stringResource(R.string.remove),
      onDone = {
        val trimmed = it.trim()
        if (trimmed.isBlank()) {
          SecureAiKeyStore.clearKey(context, aiProvider)
          legacyOpenRouterApiKey = ""
          LyricsTranslationHelper.cancelTranslation()
          LyricsTranslationHelper.resetStatus()
        } else {
          SecureAiKeyStore.saveKey(context, aiProvider, trimmed)
          legacyOpenRouterApiKey = ""
        }
        showApiKeyDialog = false
      },
      onDismiss = { showApiKeyDialog = false },
    )
  }

  if (showDeeplApiKeyDialog) {
    TextFieldDialog(
      title = { Text("DeepL ${stringResource(R.string.ai_api_key)}") },
      icon = { Icon(painterResource(R.drawable.key), null) },
      initialTextFieldValue = TextFieldValue(text = deeplApiKey),
      isInputValid = { true },
      onReset =
        if (deeplApiKey.isNotEmpty()) {
          {
            SecureAiKeyStore.clearKey(context, "DeepL")
            legacyDeeplApiKey = ""
            LyricsTranslationHelper.cancelTranslation()
            LyricsTranslationHelper.resetStatus()
          }
        } else null,
      resetText = stringResource(R.string.remove),
      onDone = {
        val trimmed = it.trim()
        if (trimmed.isBlank()) {
          SecureAiKeyStore.clearKey(context, "DeepL")
          legacyDeeplApiKey = ""
          LyricsTranslationHelper.cancelTranslation()
          LyricsTranslationHelper.resetStatus()
        } else {
          SecureAiKeyStore.saveKey(context, "DeepL", trimmed)
          legacyDeeplApiKey = ""
        }
        showDeeplApiKeyDialog = false
      },
      onDismiss = { showDeeplApiKeyDialog = false },
    )
  }

  if (showDeeplFormalityDialog) {
    EnumDialog(
      onDismiss = { showDeeplFormalityDialog = false },
      onSelect = {
        deeplFormality = it
        showDeeplFormalityDialog = false
      },
      title = stringResource(R.string.ai_deepl_formality),
      current = deeplFormality,
      values = listOf("default", "more", "less"),
      valueText = {
        when (it) {
          "default" -> stringResource(R.string.ai_deepl_formality_default)
          "more" -> stringResource(R.string.ai_deepl_formality_more)
          "less" -> stringResource(R.string.ai_deepl_formality_less)
          else -> it
        }
      },
    )
  }

  if (showBaseUrlDialog && aiProvider == "Custom") {
    TextFieldDialog(
      title = { Text(stringResource(R.string.ai_base_url)) },
      icon = { Icon(painterResource(R.drawable.link), null) },
      initialTextFieldValue = TextFieldValue(text = openRouterBaseUrl),
      onDone = {
        var url = it.trim()
        if (url.isNotBlank()) {
          if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
          }
          if (!OpenRouterService.isUrlSafe(url)) {
            android.widget.Toast.makeText(
                context,
                "Invalid or restricted endpoint destination",
                android.widget.Toast.LENGTH_SHORT,
              )
              .show()
            return@TextFieldDialog
          }
          if (!url.endsWith("/chat/completions") && !url.endsWith("/messages")) {
            url =
              when {
                url.endsWith("/v1") -> "$url/chat/completions"
                url.endsWith("/v1/") -> "${url}chat/completions"
                url.endsWith("/") -> "${url}chat/completions"
                else -> "$url/chat/completions"
              }
          }
        }
        openRouterBaseUrl = url
        showBaseUrlDialog = false
      },
      onDismiss = { showBaseUrlDialog = false },
    )
  }

  if (showModelDialog) {
    EnumDialog(
      onDismiss = { showModelDialog = false },
      onSelect = {
        if (it == "custom_input") {
          showCustomModelInput = true
          showModelDialog = false
        } else {
          openRouterModel = it
          showModelDialog = false
        }
      },
      title = stringResource(R.string.ai_model),
      current = if (openRouterModel in commonModels) openRouterModel else "custom_input",
      values = commonModels + "custom_input",
      valueText = { if (it == "custom_input") "Custom" else it },
    )
  }

  if (showCustomModelInput) {
    TextFieldDialog(
      title = { Text(stringResource(R.string.ai_model)) },
      icon = { Icon(painterResource(R.drawable.discover_tune), null) },
      initialTextFieldValue = TextFieldValue(text = openRouterModel),
      onDone = {
        openRouterModel = it
        showCustomModelInput = false
      },
      onDismiss = { showCustomModelInput = false },
    )
  }

  Column(
    Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
      )
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
      ),
    )

    Spacer(modifier = Modifier.height(16.dp))

    // Animated AI BYOK Hero Card
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .luminousGlassSurface(
            shape = ColorOS17Tokens.CardShape,
            glassAlpha = ColorOS17Tokens.GLASS_ALPHA_ELEVATED,
          )
          .aiGlowBorder(
            shape = ColorOS17Tokens.CardShape,
            active = isByokActive,
            strokeWidth = 1.25.dp,
            glowAlpha = if (isByokActive) 0.24f else 0.0f,
          )
          .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(13.dp))
              .background(
                if (isByokActive) AiVisualTokens.SoftIndigo.copy(alpha = 0.22f)
                else if (isLight) Color.Black.copy(alpha = 0.06f)
                else Color.White.copy(alpha = 0.08f),
              ),
          contentAlignment = Alignment.Center,
        ) {
          AiSparkleIcon(
            active = isByokActive,
            thinking = isTesting,
            modifier = Modifier.size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isByokActive) "AI Layer Active" else "Optional AI Layer (BYOK)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (isByokActive) {
                "$aiProvider · Encrypted on device"
              } else {
                "Add an OpenRouter or Gemini key to unlock Vibe Search & Song Meanings"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Quick BYOK Provider Pills (all 17 providers remain available below)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AiEndpointProvider.entries.forEach { preset ->
          val selected = aiProvider.equals(preset.id, ignoreCase = true)
          Box(
            modifier =
              Modifier.weight(1f)
                .pressDepth(
                  pressedScale = MotionTokens.PRESS_SCALE_CONTROL,
                  shape = ColorOS17Tokens.PillShape,
                )
                .clip(ColorOS17Tokens.PillShape)
                .background(
                  when {
                    selected -> AiVisualTokens.SoftIndigo.copy(alpha = 0.28f)
                    isLight -> Color.Black.copy(alpha = 0.05f)
                    else -> Color.White.copy(alpha = 0.07f)
                  },
                )
                .then(
                  if (selected) {
                    Modifier.aiGlowBorder(
                      shape = ColorOS17Tokens.PillShape,
                      active = true,
                      strokeWidth = 1.dp,
                      glowAlpha = 0.14f,
                    )
                  } else Modifier,
                )
                .clickable {
                  aiProvider = preset.id
                  openRouterBaseUrl = preset.defaultBaseUrl
                  openRouterModel = preset.defaultModel
                  testStatusMessage = null
                }
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = preset.displayName,
              style =
                MaterialTheme.typography.labelLarge.copy(
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
              color =
                if (selected) AiVisualTokens.ElectricCyan
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      isAiGroup = isByokActive,
      title = stringResource(R.string.ai_provider),
      items =
        listOf(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.ai_provider)),
              icon = painterResource(R.drawable.explore_outlined),
              title = { Text(stringResource(R.string.ai_provider)) },
              description = { Text(aiProvider) },
              onClick = { showProviderDialog = true },
              trailingContent = {
                IconButton(onClick = { showProviderHelpDialog = true }) {
                  Icon(
                    painterResource(R.drawable.info),
                    contentDescription = stringResource(R.string.ai_provider_help),
                    modifier = Modifier.size(20.dp),
                  )
                }
              },
            ),
            if (aiProvider == "Custom") {
              Material3SettingsItem(
                isHighlighted = (highlightKey == stringResource(R.string.ai_base_url)),
                icon = painterResource(R.drawable.link),
                title = { Text(stringResource(R.string.ai_base_url)) },
                description = {
                  Text(openRouterBaseUrl.ifBlank { stringResource(R.string.not_set) })
                },
                onClick = { showBaseUrlDialog = true },
              )
            } else {
              null
            },
          )
          .filterNotNull(),
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = stringResource(R.string.ai_setup_guide),
      items =
        buildList {
          if (aiProvider == "DeepL") {
            add(
              Material3SettingsItem(
                isHighlighted = (highlightKey == "DeepL ${stringResource(R.string.ai_api_key)}"),
                icon = painterResource(R.drawable.key),
                title = { Text("DeepL ${stringResource(R.string.ai_api_key)}") },
                description = {
                  Text(
                    if (deeplApiKey.isNotEmpty())
                      "${"•".repeat(minOf(deeplApiKey.length, 8))} · Encrypted"
                    else stringResource(R.string.not_set),
                  )
                },
                onClick = { showDeeplApiKeyDialog = true },
                trailingContent =
                  if (deeplApiKey.isNotEmpty()) {
                    {
                      IconButton(
                        onClick = {
                          SecureAiKeyStore.clearKey(context, "DeepL")
                          legacyDeeplApiKey = ""
                          LyricsTranslationHelper.cancelTranslation()
                          LyricsTranslationHelper.resetStatus()
                        },
                      ) {
                        Icon(
                          painter = painterResource(R.drawable.close),
                          contentDescription = stringResource(R.string.remove),
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  } else null,
              ),
            )
            add(
              Material3SettingsItem(
                isHighlighted = (highlightKey == stringResource(R.string.ai_deepl_formality)),
                icon = painterResource(R.drawable.tune),
                title = { Text(stringResource(R.string.ai_deepl_formality)) },
                description = {
                  Text(
                    when (deeplFormality) {
                      "default" -> stringResource(R.string.ai_deepl_formality_default)
                      "more" -> stringResource(R.string.ai_deepl_formality_more)
                      "less" -> stringResource(R.string.ai_deepl_formality_less)
                      else -> deeplFormality
                    },
                  )
                },
                onClick = { showDeeplFormalityDialog = true },
              ),
            )
          } else {
            if (aiProvider == KiloPreset.NAME) {
              add(
                Material3SettingsItem(
                  icon = painterResource(R.drawable.key),
                  title = { Text(stringResource(R.string.ai_api_key)) },
                  description = { Text(stringResource(R.string.ai_no_api_key_required)) },
                ),
              )
            } else {
              add(
                Material3SettingsItem(
                  isHighlighted = (highlightKey == stringResource(R.string.ai_api_key)),
                  icon = painterResource(R.drawable.key),
                  title = { Text(stringResource(R.string.ai_api_key)) },
                  description = {
                    Text(
                      if (openRouterApiKey.isNotEmpty())
                        "${"•".repeat(minOf(openRouterApiKey.length, 8))} · Encrypted"
                      else stringResource(R.string.not_set),
                    )
                  },
                  onClick = { showApiKeyDialog = true },
                  trailingContent =
                    if (openRouterApiKey.isNotEmpty()) {
                      {
                        IconButton(
                          onClick = {
                            SecureAiKeyStore.clearKey(context, aiProvider)
                            legacyOpenRouterApiKey = ""
                            LyricsTranslationHelper.cancelTranslation()
                            LyricsTranslationHelper.resetStatus()
                          },
                        ) {
                          Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.remove),
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                    } else null,
                ),
              )
            }
            if (aiProvider != "DeepL") {
              add(
                Material3SettingsItem(
                  isHighlighted = (highlightKey == stringResource(R.string.ai_model)),
                  icon = painterResource(R.drawable.discover_tune),
                  title = { Text(stringResource(R.string.ai_model)) },
                  description = {
                    Text(openRouterModel.ifBlank { stringResource(R.string.not_set) })
                  },
                  onClick = {
                    if (aiProvider == "Custom" || commonModels.isEmpty()) {
                      showCustomModelInput = true
                    } else {
                      showModelDialog = true
                    }
                  },
                ),
              )
            }
          }
          add(
            Material3SettingsItem(
              icon = painterResource(R.drawable.network_node),
              title = { Text("Test Connection") },
              description = {
                AiTransitionContent(
                  targetState =
                    Triple(isTesting, testIsSuccess, testStatusMessage),
                ) { (testing, success, msg) ->
                  Text(
                    text =
                      when {
                        testing -> "Testing connection (8s timeout)…"
                        msg != null -> msg
                        else -> "Verify your provider, model, and API key"
                      },
                    color =
                      when {
                        msg != null && success -> AiVisualTokens.ElectricCyan
                        msg != null && !success -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                  )
                }
              },
              trailingContent =
                if (isTesting) {
                  {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      strokeWidth = 2.dp,
                      color = AiVisualTokens.ElectricCyan,
                    )
                  }
                } else null,
              onClick = {
                if (!isTesting) {
                  isTesting = true
                  testStatusMessage = "Testing..."
                  coroutineScope.launch {
                    try {
                      if (aiProvider == "DeepL") {
                        if (deeplApiKey.isBlank()) {
                          isTesting = false
                          testIsSuccess = false
                          testStatusMessage = "Please enter your DeepL API key before testing"
                          return@launch
                        }
                        val res = DeepLService.testConnection(deeplApiKey)
                        isTesting = false
                        if (res.isSuccess) {
                          testIsSuccess = true
                          testStatusMessage = "Connected successfully!"
                        } else {
                          testIsSuccess = false
                          testStatusMessage =
                            res.exceptionOrNull()?.message ?: "DeepL connection failed"
                        }
                      } else {
                        if (
                          openRouterApiKey.isBlank() &&
                            aiProvider != "Custom" &&
                            KiloPreset.requiresApiKey(aiProvider)
                        ) {
                          isTesting = false
                          testIsSuccess = false
                          testStatusMessage = "Please enter your $aiProvider API key before testing"
                          return@launch
                        }
                        val targetUrl =
                          if (aiProvider == "Custom") {
                            openRouterBaseUrl.ifBlank {
                              "https://openrouter.ai/api/v1/chat/completions"
                            }
                          } else {
                            aiProviders[aiProvider]?.ifBlank {
                              "https://openrouter.ai/api/v1/chat/completions"
                            } ?: "https://openrouter.ai/api/v1/chat/completions"
                          }
                        val effectiveApiKey =
                          if (aiProvider == KiloPreset.NAME) "" else openRouterApiKey
                        val res =
                          AiRepository.getInstance(context)
                            .testConnection(
                              AiRuntimeConfig(
                                providerName = aiProvider,
                                baseUrl = targetUrl,
                                model = openRouterModel,
                                apiKey = effectiveApiKey,
                                targetLanguage = translateLanguage,
                                translateMode = translateMode,
                              ),
                            )
                        isTesting = false
                        testIsSuccess = res.success
                        testStatusMessage = res.message
                      }
                    } catch (e: Exception) {
                      isTesting = false
                      testIsSuccess = false
                      testStatusMessage = e.localizedMessage ?: e.message ?: "Connection error"
                    }
                  }
                }
              },
            ),
          )
        },
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = "AI Cache",
      items =
        listOf(
          Material3SettingsItem(
            icon = painterResource(R.drawable.storage),
            title = { Text("Clear AI Cache") },
            description = {
              Text(
                if (cachedEntriesCount == 0) {
                  "No cached meanings, translations, or mood queues"
                } else {
                  "$cachedEntriesCount cached entries stored locally in ai_cache.db"
                },
              )
            },
            onClick = {
              coroutineScope.launch {
                AiRepository.getInstance(context).clearCache()
                cacheRefreshTick += 1
                android.widget.Toast.makeText(
                    context,
                    "AI cache cleared",
                    android.widget.Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            },
          ),
        ),
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = stringResource(R.string.ai_translation_mode),
      items =
        buildList {
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.ai_target_language)),
              icon = painterResource(R.drawable.language),
              title = { Text(stringResource(R.string.ai_target_language)) },
              description = { Text(LanguageCodeToName[translateLanguage] ?: translateLanguage) },
              onClick = { showLanguageDialog = true },
            ),
          )
        },
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      title = stringResource(R.string.ai_recommendations),
      items =
        buildList {
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.ai_recommendations)),
              icon = painterResource(R.drawable.ai_pfp),
              tintIcon = false,
              iconShape = androidx.compose.foundation.shape.CircleShape,
              title = { Text(stringResource(R.string.ai_recommendations)) },
              description = { Text(stringResource(R.string.ai_recommendations_desc)) },
              trailingContent = {
                EchoSwitch(
                  checked = aiRecommendations,
                  onCheckedChange = { aiRecommendations = it },
                )
              },
              onClick = { aiRecommendations = !aiRecommendations },
            ),
          )
          add(
            Material3SettingsItem(
              icon = painterResource(R.drawable.tast),
              tintIcon = false,
              iconShape = androidx.compose.foundation.shape.CircleShape,
              title = { Text("Create from Taste") },
              description = { Text("Daily update of a playlist from your taste history") },
              trailingContent = {
                EchoSwitch(
                  checked = createFromTasteDaily,
                  onCheckedChange = { createFromTasteDaily = it },
                )
              },
              onClick = { createFromTasteDaily = !createFromTasteDaily },
            ),
          )
        },
    )

    if (showRefreshDialog) {
      echo.music.iad1tya.ui.component.RefreshAiRecommendationDialog(
        onDismiss = { showRefreshDialog = false },
      )
    }

    if (showTasteGenerationDialog) {
      echo.music.iad1tya.ui.component.CreateFromTasteDialog(
        onDismiss = { showTasteGenerationDialog = false },
        onPlaylistCreated = { showTasteGenerationDialog = false },
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }

  TopAppBar(
    title = { Text(stringResource(R.string.ai_lyrics_translation)) },
    navigationIcon = {
      IconButton(onClick = { navController.navigateUp() }) {
        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
      }
    },
    colors =
      androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor =
          if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
            Color.White.copy(alpha = 0.85f)
          } else {
            ColorOS17Tokens.AmoledBase.copy(alpha = 0.88f)
          },
      ),
  )
}
