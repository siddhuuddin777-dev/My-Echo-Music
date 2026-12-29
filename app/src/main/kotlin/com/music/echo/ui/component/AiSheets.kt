package echo.music.iad1tya.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.R
import echo.music.iad1tya.ai.AiRepository
import echo.music.iad1tya.ai.AiRuntimeConfig
import echo.music.iad1tya.ai.MoodQueueResult
import echo.music.iad1tya.ai.SongMeaningResult
import echo.music.iad1tya.extensions.toMediaItem
import echo.music.iad1tya.playback.queues.ListQueue
import echo.music.iad1tya.ui.theme.AiSparkleIcon
import echo.music.iad1tya.ui.theme.AiTransitionContent
import echo.music.iad1tya.ui.theme.AiVisualTokens
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import echo.music.iad1tya.ui.theme.MotionTokens
import echo.music.iad1tya.ui.theme.aiGlowBorder
import echo.music.iad1tya.ui.theme.aiShimmer
import echo.music.iad1tya.ui.theme.luminousGlassSurface
import echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface AiUiState<out T> {
  data object Idle : AiUiState<Nothing>
  data object Loading : AiUiState<Nothing>
  data class Success<T>(val data: T) : AiUiState<T>
  data class Error(val message: String) : AiUiState<Nothing>
}

private val VIBE_PRESETS =
  listOf(
    "Late-night drive",
    "Rainy acoustic",
    "Deep focus",
    "Upbeat morning",
    "Sunset chill",
  )

/**
 * Floating `28dp` Luminous Glass modal sheet for BYOK AI Vibe Queue search.
 * Only opened when [AiRuntimeConfig.isConfigured] is true.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiVibeSearchSheet(
  isVisible: Boolean,
  config: AiRuntimeConfig,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val playerConnection = LocalPlayerConnection.current
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var prompt by remember { mutableStateOf("") }
  var state by remember { mutableStateOf<AiUiState<Pair<MoodQueueResult, List<SongItem>>>>(AiUiState.Idle) }

  val sheetContainer =
    when {
      isPowerSaveMode -> if (isLight) Color(0xFFF2F2F7) else ColorOS17Tokens.AmoledBase
      isLight -> ColorOS17Tokens.LightSheetContainer
      else -> ColorOS17Tokens.DarkSheetContainer
    }

  fun runVibeSearch(input: String) {
    val clean = input.trim()
    if (clean.isEmpty() || state is AiUiState.Loading) return
    prompt = clean
    state = AiUiState.Loading
    scope.launch {
      val repo = AiRepository.getInstance(context)
      val queueRes =
        repo.getMoodQueue(
          config = config,
          query = clean,
          count = 8,
          isPowerSaveMode = isPowerSaveMode,
          isBackgroundPrefetch = false,
        )
      queueRes.fold(
        onSuccess = { moodQueue ->
          val resolved =
            withContext(Dispatchers.IO) {
              coroutineScope {
                moodQueue.queries
                  .take(8)
                  .map { q ->
                    async {
                      YouTube.search(q, YouTube.SearchFilter.FILTER_SONG)
                        .getOrNull()
                        ?.items
                        ?.filterIsInstance<SongItem>()
                        ?.firstOrNull()
                    }
                  }
                  .awaitAll()
                  .filterNotNull()
                  .distinctBy { it.id }
              }
            }
          state = AiUiState.Success(moodQueue to resolved)
        },
        onFailure = { err ->
          state = AiUiState.Error(err.message ?: "Could not generate vibe queue.")
        },
      )
    }
  }

  AnimatedBottomSheet(
    isVisible = isVisible,
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = ColorOS17Tokens.SheetShape,
    containerColor = sheetContainer,
    dragHandle = {
      Box(
        modifier =
          Modifier.padding(vertical = 12.dp)
            .size(width = ColorOS17Tokens.DragHandleWidth, height = ColorOS17Tokens.DragHandleHeight)
            .clip(ColorOS17Tokens.PillShape)
            .background(
              if (isLight) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.24f),
            ),
      )
    },
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AiSparkleIcon(
          active = true,
          thinking = state is AiUiState.Loading,
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Smart Vibe Match",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${config.providerName} · ${config.model}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            painter = painterResource(R.drawable.close),
            contentDescription = "Close",
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Iridescent AI prompt bar
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .luminousGlassSurface(
              shape = ColorOS17Tokens.PillShape,
              glassAlpha = ColorOS17Tokens.GLASS_ALPHA_ELEVATED,
            )
            .aiGlowBorder(
              shape = ColorOS17Tokens.PillShape,
              active = true,
              strokeWidth = 1.25.dp,
              glowAlpha = 0.22f,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.weight(1f)) {
          if (prompt.isEmpty()) {
            Text(
              text = "Describe a mood, scene, or tempo…",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = prompt,
            onValueChange = { prompt = it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runVibeSearch(prompt) }),
            textStyle =
              TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
              ),
            cursorBrush = SolidColor(AiVisualTokens.ElectricCyan),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(ColorOS17Tokens.PillShape)
              .background(AiVisualTokens.SoftIndigo.copy(alpha = 0.85f))
              .clickable(enabled = prompt.isNotBlank() && state !is AiUiState.Loading) {
                runVibeSearch(prompt)
              },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.arrow_forward),
            contentDescription = "Generate",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        VIBE_PRESETS.forEach { preset ->
          Box(
            modifier =
              Modifier.pressDepth(
                  pressedScale = MotionTokens.PRESS_SCALE_CONTROL,
                  shape = ColorOS17Tokens.PillShape,
                )
                .luminousGlassSurface(
                  shape = ColorOS17Tokens.PillShape,
                  glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
                )
                .clickable { runVibeSearch(preset) }
                .padding(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Text(
              text = preset,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      AiTransitionContent(targetState = state) { current ->
        when (current) {
          AiUiState.Idle -> {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .luminousGlassSurface(
                    shape = ColorOS17Tokens.CardShape,
                    glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
                  )
                  .padding(18.dp),
            ) {
              Text(
                text = "Uses your own API key directly with 5–8s timeouts and caches results locally in Room so repeated vibes load instantaneously.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          AiUiState.Loading -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              repeat(4) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(54.dp)
                      .aiShimmer(shape = RoundedCornerShape(16.dp), active = true),
                )
              }
            }
          }
          is AiUiState.Error -> {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .luminousGlassSurface(
                    shape = ColorOS17Tokens.CardShape,
                    glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
                    accentTint = MaterialTheme.colorScheme.error,
                  )
                  .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = current.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
              )
              TextButton(onClick = { runVibeSearch(prompt) }) {
                Text("Retry")
              }
            }
          }
          is AiUiState.Success -> {
            val (queue, songs) = current.data
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = queue.moodLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "${songs.size} playable tracks found",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (songs.isNotEmpty() && playerConnection != null) {
                  Button(
                    onClick = {
                      playerConnection.playQueue(
                        ListQueue(
                          title = queue.moodLabel,
                          items = songs.map { it.toMediaItem() },
                        ),
                      )
                      onDismiss()
                    },
                    shape = ColorOS17Tokens.PillShape,
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = AiVisualTokens.SoftIndigo,
                        contentColor = Color.White,
                      ),
                  ) {
                    Text("Play Queue")
                  }
                }
              }

              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .luminousGlassSurface(
                      shape = ColorOS17Tokens.CardShape,
                      glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
                    ),
              ) {
                if (songs.isEmpty()) {
                  queue.queries.forEach { q ->
                    Text(
                      text = q,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                  }
                } else {
                  songs.forEachIndexed { idx, song ->
                    Row(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clickable {
                            playerConnection?.playQueue(
                              ListQueue(
                                title = queue.moodLabel,
                                items = songs.map { it.toMediaItem() },
                                startIndex = idx,
                              ),
                            )
                            onDismiss()
                          }
                          .padding(horizontal = 16.dp, vertical = 12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = song.title,
                          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = song.artists.joinToString(", ") { it.name },
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Icon(
                        painter = painterResource(R.drawable.play),
                        contentDescription = "Play",
                        tint = AiVisualTokens.ElectricCyan,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    if (idx < songs.lastIndex) {
                      Box(
                        modifier =
                          Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(0.5.dp)
                            .background(Color.White.copy(alpha = 0.08f)),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Floating `28dp` Luminous Glass modal sheet displaying cached AI song meaning and themes.
 * Only opened when [AiRuntimeConfig.isConfigured] is true.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSongMeaningSheet(
  isVisible: Boolean,
  config: AiRuntimeConfig,
  songId: String,
  title: String,
  artist: String,
  album: String?,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var state by remember(songId) { mutableStateOf<AiUiState<SongMeaningResult>>(AiUiState.Loading) }
  var retryTick by remember(songId) { mutableStateOf(0) }

  LaunchedEffect(isVisible, songId, retryTick) {
    if (!isVisible) return@LaunchedEffect
    state = AiUiState.Loading
    val res =
      AiRepository.getInstance(context)
        .getSongMeaning(
          config = config,
          songId = songId,
          title = title,
          artist = artist,
          album = album,
          isPowerSaveMode = isPowerSaveMode,
          isBackgroundPrefetch = false,
        )
    state =
      res.fold(
        onSuccess = { AiUiState.Success(it) },
        onFailure = { AiUiState.Error(it.message ?: "Could not load song meaning.") },
      )
  }

  val sheetContainer =
    when {
      isPowerSaveMode -> if (isLight) Color(0xFFF2F2F7) else ColorOS17Tokens.AmoledBase
      isLight -> ColorOS17Tokens.LightSheetContainer
      else -> ColorOS17Tokens.DarkSheetContainer
    }

  AnimatedBottomSheet(
    isVisible = isVisible,
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = ColorOS17Tokens.SheetShape,
    containerColor = sheetContainer,
    dragHandle = {
      Box(
        modifier =
          Modifier.padding(vertical = 12.dp)
            .size(width = ColorOS17Tokens.DragHandleWidth, height = ColorOS17Tokens.DragHandleHeight)
            .clip(ColorOS17Tokens.PillShape)
            .background(
              if (isLight) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.24f),
            ),
      )
    },
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AiSparkleIcon(
          active = true,
          thinking = state is AiUiState.Loading,
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            painter = painterResource(R.drawable.close),
            contentDescription = "Close",
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      AiTransitionContent(targetState = state) { current ->
        when (current) {
          AiUiState.Idle,
          AiUiState.Loading -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Box(
                modifier =
                  Modifier.fillMaxWidth(0.35f)
                    .height(28.dp)
                    .aiShimmer(shape = ColorOS17Tokens.PillShape, active = true),
              )
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(110.dp)
                    .aiShimmer(shape = ColorOS17Tokens.CardShape, active = true),
              )
            }
          }
          is AiUiState.Error -> {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .luminousGlassSurface(
                    shape = ColorOS17Tokens.CardShape,
                    glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
                    accentTint = MaterialTheme.colorScheme.error,
                  )
                  .padding(16.dp),
            ) {
              Text(
                text = current.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
              )
              TextButton(onClick = { retryTick += 1 }) {
                Text("Retry")
              }
            }
          }
          is AiUiState.Success -> {
            val meaning = current.data
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .luminousGlassSurface(
                    shape = ColorOS17Tokens.CardShape,
                    glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
                  )
                  .aiGlowBorder(
                    shape = ColorOS17Tokens.CardShape,
                    active = true,
                    strokeWidth = 1.dp,
                    glowAlpha = 0.16f,
                  )
                  .padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (meaning.mood.isNotBlank()) {
                Box(
                  modifier =
                    Modifier.clip(ColorOS17Tokens.PillShape)
                      .background(AiVisualTokens.SoftIndigo.copy(alpha = 0.22f))
                      .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                  Text(
                    text = meaning.mood,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = AiVisualTokens.ElectricCyan,
                  )
                }
              }

              Text(
                text = meaning.summary,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                color = MaterialTheme.colorScheme.onSurface,
              )

              if (meaning.themes.isNotEmpty()) {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  meaning.themes.forEach { theme ->
                    Box(
                      modifier =
                        Modifier.luminousGlassSurface(
                            shape = ColorOS17Tokens.PillShape,
                            glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
                          )
                          .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                      Text(
                        text = theme,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
