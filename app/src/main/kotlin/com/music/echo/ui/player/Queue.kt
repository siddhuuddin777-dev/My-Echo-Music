package echo.music.iad1tya.ui.player

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import echo.music.iad1tya.LocalListenTogetherManager
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.R
import echo.music.iad1tya.constants.ListItemHeight
import echo.music.iad1tya.constants.PlayerBackgroundStyle
import echo.music.iad1tya.constants.QueueEditLockKey
import echo.music.iad1tya.constants.ShowCommentButtonKey
import echo.music.iad1tya.constants.UseNewPlayerDesignKey
import echo.music.iad1tya.echomusic.AudioDeviceBottomSheet
import echo.music.iad1tya.echomusic.isBluetoothHeadphoneConnected
import echo.music.iad1tya.extensions.metadata
import echo.music.iad1tya.extensions.move
import echo.music.iad1tya.extensions.toggleRepeatMode
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.ui.component.ActionPromptDialog
import echo.music.iad1tya.ui.component.BottomSheet
import echo.music.iad1tya.ui.component.BottomSheetState
import echo.music.iad1tya.ui.component.DefaultDialog
import echo.music.iad1tya.ui.component.LocalBottomSheetPageState
import echo.music.iad1tya.ui.component.LocalMenuState
import echo.music.iad1tya.ui.component.MediaMetadataListItem
import echo.music.iad1tya.ui.component.NothingDottedDivider
import echo.music.iad1tya.ui.component.NothingPillButton
import echo.music.iad1tya.ui.component.NothingSectionHeader
import echo.music.iad1tya.ui.component.pressDepth
import echo.music.iad1tya.ui.component.rimLightBorder
import echo.music.iad1tya.ui.menu.PlayerMenu
import echo.music.iad1tya.ui.menu.QueueMenu
import echo.music.iad1tya.ui.menu.SelectionMediaMetadataMenu
import echo.music.iad1tya.ui.screens.CommentSheet
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import echo.music.iad1tya.ui.theme.NothingRed
import echo.music.iad1tya.ui.theme.NothingTextStyles
import echo.music.iad1tya.ui.theme.cyberpunk
import echo.music.iad1tya.ui.theme.isCyberpunkTheme
import echo.music.iad1tya.ui.theme.isNothingTheme
import echo.music.iad1tya.ui.theme.luminousGlassSurface
import echo.music.iad1tya.ui.theme.nothing
import echo.music.iad1tya.ui.utils.ShowMediaInfo
import echo.music.iad1tya.utils.listItemShape
import echo.music.iad1tya.utils.makeTimeString
import echo.music.iad1tya.utils.rememberPreference
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@SuppressLint("UnrememberedMutableState")
@OptIn(
  ExperimentalFoundationApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun Queue(
  state: BottomSheetState,
  playerBottomSheetState: BottomSheetState,
  navController: NavController,
  modifier: Modifier = Modifier,
  background: Color,
  onBackgroundColor: Color,
  TextBackgroundColor: Color,
  textButtonColor: Color,
  iconButtonColor: Color,
  pureBlack: Boolean,
  showInlineLyrics: Boolean,
  playerBackground: PlayerBackgroundStyle = PlayerBackgroundStyle.DEFAULT,
  isEpisode: Boolean = false,
  onToggleLyrics: () -> Unit = {},
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val clipboardManager = LocalClipboard.current
  val menuState = LocalMenuState.current
  val bottomSheetPageState = LocalBottomSheetPageState.current
  var showAudioDeviceBottomSheet by remember { mutableStateOf(false) }

  val isBluetoothConnected by
    produceState(initialValue = isBluetoothHeadphoneConnected(context)) {
      val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

      val receiver =
        object : BroadcastReceiver() {
          override fun onReceive(context: Context, intent: Intent) {
            value = isBluetoothHeadphoneConnected(context)
          }
        }

      val callback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(
              addedDevices: Array<out android.media.AudioDeviceInfo>?,
            ) {
              value = isBluetoothHeadphoneConnected(context)
            }

            override fun onAudioDevicesRemoved(
              removedDevices: Array<out android.media.AudioDeviceInfo>?,
            ) {
              value = isBluetoothHeadphoneConnected(context)
            }
          }
        } else null

      val filter =
        IntentFilter().apply {
          addAction(AudioManager.ACTION_HEADSET_PLUG)
          addAction("android.bluetooth.adapter.action.STATE_CHANGED")
          addAction("android.bluetooth.device.action.ACL_CONNECTED")
          addAction("android.bluetooth.device.action.ACL_DISCONNECTED")
          addAction("android.media.AUDIO_BECOMING_NOISY")
        }

      androidx.core.content.ContextCompat.registerReceiver(
        context,
        receiver,
        filter,
        androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && callback != null) {
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
      }

      awaitDispose {
        context.unregisterReceiver(receiver)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && callback != null) {
          audioManager.unregisterAudioDeviceCallback(callback)
        }
      }
    }

  val listenTogetherManager = LocalListenTogetherManager.current
  val isListenTogetherGuest by
    listenTogetherManager?.guestPlaybackRestricted?.collectAsState(initial = false)
      ?: remember { mutableStateOf(false) }

  val playerConnection = LocalPlayerConnection.current ?: return
  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val repeatMode by playerConnection.repeatMode.collectAsState()

  // On-demand Nothing Phone (4a) Glyph Bar visualizer — ALWAYS defaults to OFF.
  var glyphEnabled by remember { mutableStateOf(false) }
  val glyphController =
    remember(context) {
      echo.music.iad1tya.ui.utils.GlyphBarVisualizerController(
        echo.music.iad1tya.ui.utils.ReflectionGlyphBackend(context),
      )
    }
  val audioSessionId by
    androidx.compose.runtime.produceState(
      initialValue = playerConnection.player.audioSessionId,
      key1 = playerConnection.player,
    ) {
      val listener =
        object : Player.Listener {
          override fun onAudioSessionIdChanged(audioSessionId: Int) {
            value = audioSessionId
          }
        }
      value = playerConnection.player.audioSessionId
      playerConnection.player.addListener(listener)
      awaitDispose { playerConnection.player.removeListener(listener) }
    }
  val recordAudioPermissionLauncher =
    androidx.activity.compose.rememberLauncherForActivityResult(
      contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
      if (granted) {
        if (!glyphController.isAvailable) {
          glyphEnabled = false
          Toast.makeText(context, "Glyph Interface unavailable on this device", Toast.LENGTH_SHORT)
            .show()
        } else {
          glyphEnabled = true
        }
      } else {
        glyphEnabled = false
        Toast.makeText(context, "Audio permission required for Glyph visualizer", Toast.LENGTH_SHORT)
          .show()
      }
    }
  val toggleGlyph: () -> Unit = {
    val turningOn = !glyphEnabled
    haptic.performHapticFeedback(
      if (turningOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
    )
    if (!turningOn) {
      glyphEnabled = false
    } else if (!glyphController.isAvailable) {
      Toast.makeText(context, "Glyph Interface unavailable on this device", Toast.LENGTH_SHORT)
        .show()
    } else if (
      androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.RECORD_AUDIO,
      ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
      glyphEnabled = true
    } else {
      recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
    }
  }
  LaunchedEffect(glyphEnabled, isPlaying, audioSessionId) {
    val active = glyphEnabled && isPlaying
    playerConnection.service.setGlyphVisualizerActive(active)
    if (active) {
      delay(80L)
      glyphController.start(
        audioSessionId = playerConnection.player.audioSessionId,
        onUnavailable = {
          glyphEnabled = false
          playerConnection.service.setGlyphVisualizerActive(false)
        },
      )
    } else {
      glyphController.stop()
      if (!isPlaying && glyphEnabled) {
        glyphEnabled = false
      }
    }
  }
  androidx.compose.runtime.DisposableEffect(glyphController, playerConnection) {
    onDispose {
      glyphController.stop()
      playerConnection.service.setGlyphVisualizerActive(false)
    }
  }

  val currentWindowIndex by playerConnection.currentWindowIndex.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
  val currentSong by playerConnection.currentSong.collectAsState(initial = null)
  val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()

  val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)

  val selectedSongs = remember { mutableStateListOf<MediaMetadata>() }
  val selectedItems = remember { mutableStateListOf<Timeline.Window>() }

  val castHandler =
    remember(playerConnection) {
      try {
        playerConnection.service.castConnectionHandler
      } catch (e: Exception) {
        null
      }
    }
  val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }
  val castIsPlaying by
    castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }

  var inSelectMode by rememberSaveable { mutableStateOf(false) }
  val selection =
    rememberSaveable(
      saver =
        listSaver<MutableList<String>, String>(
          save = { it.toList() },
          restore = { it.toMutableStateList() },
        ),
    ) {
      mutableStateListOf()
    }
  val onExitSelectionMode = {
    inSelectMode = false
    selection.clear()
  }
  if (inSelectMode) {
    BackHandler(onBack = onExitSelectionMode)
  }

  var locked by rememberPreference(QueueEditLockKey, defaultValue = false)

  val (useNewPlayerDesign) =
    rememberPreference(UseNewPlayerDesignKey, defaultValue = true)
  val (showCommentButton) = rememberPreference(ShowCommentButtonKey, defaultValue = false)

  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  var dismissJob: Job? by remember { mutableStateOf(null) }

  var showSleepTimerDialog by remember { mutableStateOf(false) }
  var sleepTimerValue by remember { mutableFloatStateOf(30f) }
  val sleepTimerEnabled =
    remember(
      playerConnection.service.sleepTimer.triggerTime,
      playerConnection.service.sleepTimer.pauseWhenSongEnd,
    ) {
      playerConnection.service.sleepTimer.isActive
    }
  var sleepTimerTimeLeft by remember { mutableLongStateOf(0L) }
  var showCommentSheet by rememberSaveable { mutableStateOf(false) }
  var showClearQueueDialog by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(sleepTimerEnabled) {
    if (sleepTimerEnabled) {
      while (isActive) {
        sleepTimerTimeLeft =
          if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
            playerConnection.player.duration - playerConnection.player.currentPosition
          } else {
            playerConnection.service.sleepTimer.triggerTime - System.currentTimeMillis()
          }
        delay(1000L)
      }
    }
  }

  BottomSheet(
    state = state,
    modifier = modifier,
    background = { Box(Modifier.fillMaxSize().background(Color.Unspecified)) },
    collapsedContent = {
      val isNothing = MaterialTheme.isNothingTheme
      val nothingTokens = MaterialTheme.nothing
      val isCyberpunk = MaterialTheme.isCyberpunkTheme
      val cyber = MaterialTheme.cyberpunk
      val isStandardAmoled = !isNothing && !isCyberpunk
      if (isStandardAmoled) {
        val isPowerSaveMode = echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode.current
        val pillBg = if (isPowerSaveMode) Color(0xFF1A1A1A) else Color.White.copy(alpha = 0.11f)
        val pillBorder = Color.White.copy(alpha = 0.16f)
        val dividerColor = Color.White.copy(alpha = 0.12f)
        val inactiveFg = Color.White.copy(alpha = 0.85f)
        val activeSegmentBg = Color.White.copy(alpha = 0.22f)
        val reducedMotion = echo.music.iad1tya.ui.utils.LocalReducedMotion.current

        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 8.dp)
              .windowInsetsPadding(
                WindowInsets.systemBars.only(
                  WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ),
              ),
        ) {
          // Left: Queue list
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(46.dp)
                .pressDepth(pressedScale = 0.94f, shape = CircleShape)
                .clip(CircleShape)
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                  state.expandSoft()
                },
          ) {
            Icon(
              painter = painterResource(id = R.drawable.queue_music),
              contentDescription = stringResource(R.string.queue),
              tint = inactiveFg,
              modifier = Modifier.size(25.dp),
            )
          }

          // Center: Joined translucent pill (Cast/Output | Glyph Bar | Sleep Timer)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
              Modifier.height(46.dp)
                .clip(CircleShape)
                .background(pillBg)
                .border(1.dp, pillBorder, CircleShape),
          ) {
            // Cast / Audio Output
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.fillMaxHeight()
                  .width(50.dp)
                  .background(if (isCasting) activeSegmentBg else Color.Transparent)
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    showAudioDeviceBottomSheet = true
                  },
            ) {
              Icon(
                painter =
                  painterResource(
                    when {
                      isCasting -> R.drawable.cast_connected
                      isBluetoothConnected -> R.drawable.headset_applemusic
                      else -> R.drawable.speaker_apple
                    },
                  ),
                contentDescription = null,
                tint = if (isCasting) Color.White else inactiveFg,
                modifier = Modifier.size(21.dp),
              )
            }

            Box(
              modifier = Modifier.width(0.5.dp).height(22.dp).background(dividerColor),
            )

            // On-demand Nothing Phone (4a) Glyph Bar visualizer (defaults OFF)
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.fillMaxHeight()
                  .width(46.dp)
                  .background(if (glyphEnabled) activeSegmentBg else Color.Transparent)
                  .clickable(enabled = !isListenTogetherGuest) { toggleGlyph() },
            ) {
              val glyphIconScale by
                androidx.compose.animation.core.animateFloatAsState(
                  targetValue = if (glyphEnabled) 1.08f else 1f,
                  animationSpec =
                    if (reducedMotion) androidx.compose.animation.core.snap()
                    else androidx.compose.animation.core.tween(120),
                  label = "glyphIconScale",
                )
              Icon(
                painter = painterResource(id = R.drawable.ic_glyph_bar),
                contentDescription = "Glyph Bar Visualizer",
                tint = if (glyphEnabled) Color.White else inactiveFg,
                modifier =
                  Modifier.size(20.dp).graphicsLayer {
                    scaleX = glyphIconScale
                    scaleY = glyphIconScale
                  },
              )
            }

            Box(
              modifier = Modifier.width(0.5.dp).height(22.dp).background(dividerColor),
            )

            // Sleep Timer
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.fillMaxHeight()
                  .width(if (sleepTimerEnabled) 72.dp else 50.dp)
                  .background(if (sleepTimerEnabled) activeSegmentBg else Color.Transparent)
                  .clickable(enabled = !isListenTogetherGuest) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    if (sleepTimerEnabled) {
                      playerConnection.service.sleepTimer.clear()
                    } else {
                      showSleepTimerDialog = true
                    }
                  },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  painter = painterResource(id = R.drawable.bedtime),
                  contentDescription = stringResource(R.string.sleep_timer),
                  tint = if (sleepTimerEnabled) Color.White else inactiveFg,
                  modifier = Modifier.size(20.dp),
                )
                if (sleepTimerEnabled) {
                  Text(
                    text = makeTimeString(sleepTimerTimeLeft.coerceAtLeast(0)),
                    style =
                      MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = 10.sp,
                      ),
                    color = Color.White,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          // Right: Lyrics
          if (!isEpisode) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(46.dp)
                  .pressDepth(pressedScale = 0.94f, shape = CircleShape)
                  .clip(CircleShape)
                  .background(if (showInlineLyrics) activeSegmentBg else Color.Transparent)
                  .clickable {
                    haptic.performHapticFeedback(
                      if (showInlineLyrics) HapticFeedbackType.ToggleOff
                      else HapticFeedbackType.ToggleOn,
                    )
                    onToggleLyrics()
                  },
            ) {
              Icon(
                painter = painterResource(id = R.drawable.lyrics),
                contentDescription = stringResource(R.string.lyrics),
                tint = if (showInlineLyrics) Color.White else inactiveFg,
                modifier = Modifier.size(22.dp),
              )
            }
          } else {
            Spacer(modifier = Modifier.size(46.dp))
          }
        }
      } else if (useNewPlayerDesign) {
        val activeToggleBg =
          when {
            isNothing -> nothingTokens.textPrimary
            isCyberpunk -> cyber.accentCyan
            else -> TextBackgroundColor.copy(alpha = 0.24f)
          }
        val activeToggleFg =
          when {
            isNothing -> nothingTokens.canvas
            isCyberpunk -> cyber.canvas
            else -> Color.White
          }
        val inactiveToggleFg =
          when {
            isNothing -> nothingTokens.textPrimary
            else -> TextBackgroundColor.copy(alpha = 0.78f)
          }

        val toggleShape = ColorOS17Tokens.PillShape
        val isPowerSaveMode = echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode.current
        Row(
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 10.dp)
              .windowInsetsPadding(
                WindowInsets.systemBars.only(
                  WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ),
              ),
        ) {
          if (!isEpisode) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(44.dp)
                  .pressDepth(pressedScale = 0.97f, shape = toggleShape)
                  .clip(toggleShape)
                  .background(if (showInlineLyrics) activeToggleBg else Color.Transparent)
                  .then(
                    if (showInlineLyrics && !isNothing && !isCyberpunk) {
                      Modifier.rimLightBorder(
                        shape = toggleShape,
                        topAlpha = 0.14f,
                        bottomAlpha = 0.02f,
                      )
                    } else Modifier,
                  )
                  .clickable {
                    haptic.performHapticFeedback(
                      if (showInlineLyrics) HapticFeedbackType.ToggleOff
                      else HapticFeedbackType.ToggleOn,
                    )
                    onToggleLyrics()
                  },
            ) {
              Icon(
                painter = painterResource(id = R.drawable.lyrics),
                contentDescription = stringResource(R.string.lyrics),
                tint = if (showInlineLyrics) activeToggleFg else inactiveToggleFg,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .pressDepth(pressedScale = 0.97f, shape = toggleShape)
                .clip(toggleShape)
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                  state.expandSoft()
                },
          ) {
            Icon(
              painter = painterResource(id = R.drawable.queue_music),
              contentDescription = stringResource(R.string.queue),
              tint = inactiveToggleFg,
              modifier = Modifier.size(23.dp),
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .pressDepth(pressedScale = 0.97f, shape = toggleShape)
                .clip(toggleShape)
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                  showAudioDeviceBottomSheet = true
                },
          ) {
            Icon(
              painter =
                painterResource(
                  if (isBluetoothConnected) R.drawable.headset_applemusic
                  else R.drawable.speaker_apple,
                ),
              contentDescription = null,
              tint = inactiveToggleFg,
              modifier = Modifier.size(23.dp),
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .pressDepth(pressedScale = 0.97f, shape = toggleShape)
                .clip(toggleShape)
                .background(if (sleepTimerEnabled) activeToggleBg else Color.Transparent)
                .then(
                  if (sleepTimerEnabled && !isNothing && !isCyberpunk) {
                    Modifier.rimLightBorder(
                      shape = toggleShape,
                      topAlpha = 0.14f,
                      bottomAlpha = 0.02f,
                    )
                  } else Modifier,
                )
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                  if (sleepTimerEnabled) {
                    playerConnection.service.sleepTimer.clear()
                  } else {
                    showSleepTimerDialog = true
                  }
                },
          ) {
            Icon(
              painter = painterResource(id = R.drawable.bedtime),
              contentDescription = stringResource(R.string.sleep_timer),
              tint = if (sleepTimerEnabled) activeToggleFg else inactiveToggleFg,
              modifier = Modifier.size(22.dp),
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .pressDepth(pressedScale = 0.97f, shape = toggleShape)
                .clip(toggleShape)
                .then(
                  if (glyphEnabled && !isPowerSaveMode) {
                    Modifier.graphicsLayer {
                      shadowElevation = 10.dp.toPx()
                      ambientShadowColor =
                        (if (isNothing) NothingRed else Color.White).copy(alpha = 0.55f)
                      spotShadowColor =
                        (if (isNothing) NothingRed else Color.White).copy(alpha = 0.55f)
                      shape = toggleShape
                      clip = false
                    }
                  } else Modifier,
                )
                .background(
                  when {
                    glyphEnabled && isNothing -> NothingRed.copy(alpha = 0.28f)
                    glyphEnabled -> TextBackgroundColor.copy(alpha = 0.28f)
                    else -> Color.Transparent
                  },
                )
                .then(
                  if (glyphEnabled && !isNothing && !isCyberpunk) {
                    Modifier.rimLightBorder(
                      shape = toggleShape,
                      topAlpha = 0.14f,
                      bottomAlpha = 0.02f,
                    )
                  } else Modifier,
                )
                .clickable(enabled = !isListenTogetherGuest) { toggleGlyph() },
          ) {
            val glyphIconScale by
              androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (glyphEnabled) 1.08f else 1f,
                animationSpec =
                  echo.music.iad1tya.ui.theme.MotionTokens.snappyFloat(
                    echo.music.iad1tya.ui.utils.LocalReducedMotion.current,
                  ),
                label = "glyphIconScale",
              )
            Icon(
              painter = painterResource(id = R.drawable.ic_glyph_bar),
              contentDescription = "Glyph Bar Visualizer",
              tint = if (glyphEnabled) Color.White else inactiveToggleFg,
              modifier =
                Modifier.size(22.dp).graphicsLayer {
                  scaleX = glyphIconScale
                  scaleY = glyphIconScale
                },
            )
          }
        }
      } else {

        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 30.dp, vertical = 12.dp)
              .windowInsetsPadding(
                WindowInsets.systemBars.only(
                  WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ),
              ),
        ) {
          TextButton(onClick = { state.expandSoft() }, modifier = Modifier.wrapContentWidth()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                painter = painterResource(id = R.drawable.apple_queue),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = TextBackgroundColor,
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier.width(176.dp),
          ) {
            ToggleButton(
              checked = false,
              onCheckedChange = { showAudioDeviceBottomSheet = true },
              shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
              modifier = Modifier.height(56.dp).weight(1f),
              colors =
                ToggleButtonDefaults.toggleButtonColors(
                  containerColor = TextBackgroundColor.copy(alpha = 0.2f),
                  contentColor = TextBackgroundColor,
                  checkedContainerColor = TextBackgroundColor.copy(alpha = 0.4f),
                  checkedContentColor = TextBackgroundColor,
                ),
            ) {
              Icon(
                painter =
                  painterResource(
                    if (isBluetoothConnected) R.drawable.headset_applemusic
                    else R.drawable.speaker_apple,
                  ),
                contentDescription = null,
                modifier = Modifier.size(30.dp),
              )
            }

            ToggleButton(
              checked = glyphEnabled,
              onCheckedChange = { toggleGlyph() },
              enabled = !isListenTogetherGuest,
              shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
              modifier =
                Modifier.height(56.dp)
                  .weight(1f)
                  .graphicsLayer {
                    val s = if (glyphEnabled) 1.04f else 1f
                    scaleX = s
                    scaleY = s
                  },
              colors =
                ToggleButtonDefaults.toggleButtonColors(
                  containerColor = TextBackgroundColor.copy(alpha = 0.2f),
                  contentColor = TextBackgroundColor,
                  checkedContainerColor = TextBackgroundColor.copy(alpha = 0.56f),
                  checkedContentColor = Color.White,
                ),
            ) {
              Icon(
                painter = painterResource(id = R.drawable.ic_glyph_bar),
                contentDescription = "Glyph Bar Visualizer",
                modifier = Modifier.size(26.dp),
              )
            }

            ToggleButton(
              checked = sleepTimerEnabled,
              onCheckedChange = {
                if (!isListenTogetherGuest) {
                  if (sleepTimerEnabled) {
                    playerConnection.service.sleepTimer.clear()
                  } else {
                    showSleepTimerDialog = true
                  }
                }
              },
              shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
              modifier = Modifier.height(56.dp).weight(1f),
              colors =
                ToggleButtonDefaults.toggleButtonColors(
                  containerColor = TextBackgroundColor.copy(alpha = 0.2f),
                  contentColor = TextBackgroundColor,
                  checkedContainerColor = TextBackgroundColor.copy(alpha = 0.4f),
                  checkedContentColor = TextBackgroundColor,
                ),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  painter = painterResource(id = R.drawable.sleep_timer),
                  contentDescription = null,
                  modifier = Modifier.size(30.dp),
                )
                if (sleepTimerEnabled) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = makeTimeString(sleepTimerTimeLeft),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextBackgroundColor,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          if (!isEpisode) {
            TextButton(onClick = { onToggleLyrics() }, modifier = Modifier.wrapContentWidth()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  painter = painterResource(id = R.drawable.apple_music_me),
                  contentDescription = null,
                  modifier = Modifier.size(40.dp),
                  tint = TextBackgroundColor,
                )
              }
            }
          } else {
            Spacer(modifier = Modifier.width(64.dp))
          }
        }
      }
      if (showAudioDeviceBottomSheet) {
        AudioDeviceBottomSheet(onDismiss = { showAudioDeviceBottomSheet = false })
      }

      if (showSleepTimerDialog) {
        ActionPromptDialog(
          titleBar = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
              Text(
                text = stringResource(R.string.sleep_timer),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.headlineSmall,
              )
            }
          },
          onDismiss = { showSleepTimerDialog = false },
          onConfirm = {
            showSleepTimerDialog = false
            playerConnection.service.sleepTimer.start(sleepTimerValue.roundToInt())
          },
          onCancel = { showSleepTimerDialog = false },
          onReset = { sleepTimerValue = 30f },
          content = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text =
                  pluralStringResource(
                    R.plurals.minute,
                    sleepTimerValue.roundToInt(),
                    sleepTimerValue.roundToInt(),
                  ),
                style = MaterialTheme.typography.bodyLarge,
              )

              Spacer(Modifier.height(16.dp))

              Slider(
                value = sleepTimerValue,
                onValueChange = { sleepTimerValue = it },
                valueRange = 5f..120f,
                steps = (120 - 5) / 5 - 1,
                modifier = Modifier.fillMaxWidth(),
              )

              Spacer(Modifier.height(8.dp))

              OutlinedButton(
                onClick = {
                  showSleepTimerDialog = false
                  playerConnection.service.sleepTimer.start(-1)
                },
              ) {
                Text(stringResource(R.string.end_of_song))
              }
            }
          },
        )
      }
    },
  ) {
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val queueWindows by playerConnection.queueWindows.collectAsState()
    val automix by playerConnection.service.automixItems.collectAsState()
    val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
    val queueLength =
      remember(queueWindows) { queueWindows.sumOf { it.mediaItem.metadata!!.duration } }

    val headerItems = 1
    val lazyListState = rememberLazyListState()
    var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val currentPlayingUid =
      remember(currentWindowIndex, queueWindows) {
        if (currentWindowIndex in queueWindows.indices) {
          queueWindows[currentWindowIndex].uid
        } else null
      }

    val reorderableState =
      rememberReorderableLazyListState(
        lazyListState = lazyListState,
        scrollThresholdPadding =
          WindowInsets.systemBars
            .add(WindowInsets(top = ListItemHeight, bottom = ListItemHeight))
            .asPaddingValues(),
      ) { from, to ->
        val currentDragInfo = dragInfo
        dragInfo =
          if (currentDragInfo == null) {
            from.index to to.index
          } else {
            currentDragInfo.first to to.index
          }

        val safeFrom = (from.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)
        val safeTo = (to.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)

        mutableQueueWindows.move(safeFrom, safeTo)
        if (safeFrom != safeTo) {
          haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
      }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
      if (reorderableState.isAnyItemDragging) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      } else {
        dragInfo?.let { (from, to) ->
          haptic.performHapticFeedback(HapticFeedbackType.Confirm)
          val safeFrom = (from - headerItems).coerceIn(0, queueWindows.lastIndex)
          val safeTo = (to - headerItems).coerceIn(0, queueWindows.lastIndex)

          if (!playerConnection.player.shuffleModeEnabled) {
            playerConnection.player.moveMediaItem(safeFrom, safeTo)
          } else {
            playerConnection.player.setShuffleOrder(
              DefaultShuffleOrder(
                queueWindows
                  .map { it.firstPeriodIndex }
                  .toMutableList()
                  .move(safeFrom, safeTo)
                  .toIntArray(),
                System.currentTimeMillis(),
              ),
            )
          }
          dragInfo = null
        }
      }
    }

    LaunchedEffect(queueWindows) {
      mutableQueueWindows.apply {
        clear()
        addAll(queueWindows)
      }
    }

    LaunchedEffect(mutableQueueWindows) {
      if (currentWindowIndex != -1) {
        lazyListState.scrollToItem(currentWindowIndex)
      }
    }

    val isNothing = MaterialTheme.isNothingTheme
    val nothingTokens = MaterialTheme.nothing
    val isPowerSaveModeExpanded = echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode.current
    val queueSheetShape = echo.music.iad1tya.ui.theme.ColorOS17Tokens.SheetShape
    val queueBgColor =
      when {
        isNothing -> nothingTokens.canvas
        isPowerSaveModeExpanded -> echo.music.iad1tya.ui.theme.ColorOS17Tokens.AmoledBase
        else -> echo.music.iad1tya.ui.theme.ColorOS17Tokens.DarkSheetContainer
      }
    Column(
      modifier =
        Modifier.fillMaxSize()
          .clip(if (isNothing) RoundedCornerShape(0.dp) else queueSheetShape)
          .background(queueBgColor)
          .then(
            if (!isNothing) {
              Modifier.rimLightBorder(
                shape = queueSheetShape,
                topAlpha = 0.14f,
                bottomAlpha = 0.01f,
              )
            } else Modifier,
          ),
    ) {
      if (!isNothing) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxWidth()
              .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
              .padding(top = 10.dp, bottom = 4.dp),
        ) {
          Box(
            modifier =
              Modifier.size(
                  width = echo.music.iad1tya.ui.theme.ColorOS17Tokens.DragHandleWidth,
                  height = echo.music.iad1tya.ui.theme.ColorOS17Tokens.DragHandleHeight,
                )
                .clip(echo.music.iad1tya.ui.theme.ColorOS17Tokens.PillShape)
                .background(Color.White.copy(alpha = 0.24f)),
          )
        }
      }
      Column(
        modifier =
          Modifier.clickable(
              indication = null,
              interactionSource = remember { MutableInteractionSource() },
            ) {}
            .windowInsetsPadding(
              if (isNothing) {
                WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
              } else {
                WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
              },
            ),
      ) {
        val queueActionColors =
          if (isNothing) {
            IconButtonDefaults.filledTonalIconButtonColors(
              containerColor = nothingTokens.surface1,
              contentColor = nothingTokens.textPrimary,
            )
          } else {
            IconButtonDefaults.filledTonalIconButtonColors()
          }
        val queueActionBorder =
          if (isNothing) Modifier.border(1.dp, nothingTokens.border, CircleShape) else Modifier

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          val thumbShape = RoundedCornerShape(if (isNothing) 10.dp else 8.dp)
          AsyncImage(
            model = mediaMetadata?.thumbnailUrl,
            contentDescription = null,
            modifier =
              Modifier.size(48.dp)
                .clip(thumbShape)
                .then(
                  if (isNothing) Modifier.border(1.dp, nothingTokens.border, thumbShape)
                  else Modifier,
                ),
          )

          Spacer(Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = mediaMetadata?.title.orEmpty(),
              style =
                if (isNothing) NothingTextStyles.trackTitle
                else MaterialTheme.typography.titleMedium,
              fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
              color = if (isNothing) nothingTokens.textPrimary else LocalContentColor.current,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
              style =
                if (isNothing) NothingTextStyles.meta else MaterialTheme.typography.bodyMedium,
              color =
                if (isNothing) nothingTokens.textSecondary else MaterialTheme.colorScheme.secondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          val likeDescription =
            if (currentSong?.song?.liked == true) stringResource(R.string.action_remove_like)
            else stringResource(R.string.action_like)
          TooltipBox(
            positionProvider =
              TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(likeDescription) } },
            state = rememberTooltipState(),
          ) {
            FilledTonalIconButton(
              onClick = playerConnection::toggleLike,
              colors = queueActionColors,
              modifier = Modifier.padding(end = 8.dp).then(queueActionBorder),
            ) {
              Icon(
                painter =
                  painterResource(
                    if (currentSong?.song?.liked == true) R.drawable.favorite
                    else R.drawable.favorite_border,
                  ),
                contentDescription = likeDescription,
                tint =
                  if (currentSong?.song?.liked == true)
                    if (isNothing) NothingRed else MaterialTheme.colorScheme.error
                  else LocalContentColor.current,
              )
            }
          }

          val lockDescription =
            if (locked) stringResource(R.string.unlock_queue)
            else stringResource(R.string.lock_queue)
          TooltipBox(
            positionProvider =
              TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(lockDescription) } },
            state = rememberTooltipState(),
          ) {
            FilledTonalIconButton(
              onClick = { locked = !locked },
              colors = queueActionColors,
              modifier =
                Modifier.padding(end = 8.dp)
                  .then(
                    if (isNothing) {
                      Modifier.border(
                        1.dp,
                        if (locked) NothingRed else nothingTokens.border,
                        CircleShape,
                      )
                    } else {
                      Modifier
                    },
                  ),
            ) {
              Icon(
                painter = painterResource(if (locked) R.drawable.lock else R.drawable.lock_open),
                contentDescription = lockDescription,
                tint = if (isNothing && locked) NothingRed else LocalContentColor.current,
              )
            }
          }

          val moreDescription = stringResource(R.string.more_options)
          TooltipBox(
            positionProvider =
              TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(moreDescription) } },
            state = rememberTooltipState(),
          ) {
            FilledTonalIconButton(
              onClick = {
                menuState.show {
                  PlayerMenu(
                    mediaMetadata = mediaMetadata,
                    navController = navController,
                    playerBottomSheetState = playerBottomSheetState,
                    isQueueLocked = locked,
                    inSelectMode = inSelectMode,
                    onShowDetailsDialog = {
                      mediaMetadata?.id?.let { bottomSheetPageState.show { ShowMediaInfo(it) } }
                    },
                    onClearQueue = { showClearQueueDialog = true },
                    onDismiss = menuState::dismiss,
                  )
                }
              },
              colors = queueActionColors,
              modifier = queueActionBorder,
            ) {
              Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = moreDescription,
              )
            }
          }
        }

        if (isNothing) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NothingPillButton(
              text = stringResource(R.string.shuffle),
              iconRes = R.drawable.shuffle,
              onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
              primary = shuffleModeEnabled,
              enabled = !isListenTogetherGuest,
              modifier = Modifier.weight(1f),
            )
            NothingPillButton(
              text = stringResource(R.string.repeat),
              iconRes =
                when (repeatMode) {
                  Player.REPEAT_MODE_ALL -> R.drawable.repeat
                  Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                  else -> R.drawable.repeat
                },
              onClick = { playerConnection.player.toggleRepeatMode() },
              primary = repeatMode != Player.REPEAT_MODE_OFF,
              enabled = !isListenTogetherGuest,
              modifier = Modifier.weight(1f),
            )
            NothingPillButton(
              text = stringResource(R.string.start_an_radio),
              iconRes = R.drawable.radio,
              onClick = {
                Toast.makeText(
                    context,
                    context.getString(R.string.starting_radio),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
                playerConnection.startRadioSeamlessly()
              },
              primary = false,
              enabled = !isListenTogetherGuest,
              modifier = Modifier.weight(1f),
            )
          }

          NothingDottedDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
        } else {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ToggleButton(
              checked = shuffleModeEnabled,
              onCheckedChange = { playerConnection.player.shuffleModeEnabled = it },
              enabled = !isListenTogetherGuest,
              shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
              colors =
                ToggleButtonDefaults.toggleButtonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.weight(1f).height(56.dp),
            ) {
              val shuffleScale by
                androidx.compose.animation.core.animateFloatAsState(
                  targetValue = if (shuffleModeEnabled) 1.08f else 1f,
                  animationSpec =
                    echo.music.iad1tya.ui.theme.MotionTokens.snappyFloat(
                      echo.music.iad1tya.ui.utils.LocalReducedMotion.current,
                    ),
                  label = "queueShuffleScale",
                )
              Icon(
                painter = painterResource(R.drawable.shuffle),
                contentDescription = null,
                modifier =
                  Modifier.size(22.dp).graphicsLayer {
                    scaleX = shuffleScale
                    scaleY = shuffleScale
                  },
              )
              Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
              Text(
                text = stringResource(R.string.shuffle),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            ToggleButton(
              checked = repeatMode != Player.REPEAT_MODE_OFF,
              onCheckedChange = { playerConnection.player.toggleRepeatMode() },
              enabled = !isListenTogetherGuest,
              shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
              colors =
                ToggleButtonDefaults.toggleButtonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.weight(1f).height(56.dp),
            ) {
              val repeatIconRes =
                when (repeatMode) {
                  Player.REPEAT_MODE_ALL -> R.drawable.repeat
                  Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                  else -> R.drawable.repeat
                }
              val repeatReducedMotion = echo.music.iad1tya.ui.utils.LocalReducedMotion.current
              androidx.compose.animation.AnimatedContent(
                targetState = repeatIconRes,
                transitionSpec = {
                  echo.music.iad1tya.ui.theme.MotionTokens.stateIconTransition(
                    repeatReducedMotion,
                  )
                },
                label = "queueRepeatMorph",
              ) { iconRes ->
                Icon(
                  painter = painterResource(iconRes),
                  contentDescription = null,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
              Text(
                text = stringResource(R.string.repeat),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            ToggleButton(
              checked = false,
              onCheckedChange = {
                Toast.makeText(
                    context,
                    context.getString(R.string.starting_radio),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
                playerConnection.startRadioSeamlessly()
              },
              enabled = !isListenTogetherGuest,
              shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
              colors =
                ToggleButtonDefaults.toggleButtonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.weight(1f).height(56.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  painter = painterResource(R.drawable.radio),
                  contentDescription = null,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                Text(
                  text = stringResource(R.string.start_an_radio),
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // The DJ mix for the source playing now (playlist, album, radio).
        echo.music.iad1tya.ui.component.MixQueueSwitches()

        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (isNothing) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NothingRed))
              }
              Text(
                text =
                  if (isNothing) stringResource(R.string.continue_playing).uppercase()
                  else stringResource(R.string.continue_playing),
                style =
                  if (isNothing) NothingTextStyles.sectionHeader
                  else MaterialTheme.typography.titleMedium,
                color =
                  if (isNothing) nothingTokens.textPrimary else MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = stringResource(R.string.next_in_queue),
              style = if (isNothing) NothingTextStyles.meta else MaterialTheme.typography.bodySmall,
              color =
                if (isNothing) nothingTokens.textSecondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(
              horizontalAlignment = Alignment.End,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text =
                  pluralStringResource(R.plurals.n_song, queueWindows.size, queueWindows.size).let {
                    if (isNothing) it.uppercase() else it
                  },
                style =
                  if (isNothing) NothingTextStyles.monoIndex
                  else MaterialTheme.typography.labelSmall,
                color =
                  if (isNothing) nothingTokens.textSecondary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = makeTimeString(queueLength * 1000L),
                style =
                  if (isNothing) NothingTextStyles.monoIndex
                  else MaterialTheme.typography.labelSmall,
                color =
                  if (isNothing) nothingTokens.textSecondary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            val hasUpcomingSongs =
              currentWindowIndex != -1 && currentWindowIndex < queueWindows.lastIndex
            if (!locked && !isListenTogetherGuest && !inSelectMode && hasUpcomingSongs) {
              TooltipBox(
                positionProvider =
                  TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(stringResource(R.string.clear_queue)) } },
                state = rememberTooltipState(),
              ) {
                FilledTonalIconButton(
                  onClick = { showClearQueueDialog = true },
                  colors = queueActionColors,
                  modifier = Modifier.size(36.dp).then(queueActionBorder),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.clear_all),
                    contentDescription = stringResource(R.string.clear_queue),
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }

        AnimatedVisibility(
          visible = inSelectMode,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          val selectedSongs =
            remember(selection.toList(), mutableQueueWindows) {
              mutableQueueWindows
                .filter { it.mediaItem.mediaId in selection }
                .mapNotNull { it.mediaItem.metadata }
            }
          val selectedItems =
            remember(selection.toList(), mutableQueueWindows) {
              mutableQueueWindows.filter { it.mediaItem.mediaId in selection }
            }
          val count = selection.size
          Row(
            modifier = Modifier.height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onExitSelectionMode,
            ) {
              Icon(
                painter = painterResource(R.drawable.close),
                contentDescription = null,
              )
            }
            Text(
              text = pluralStringResource(R.plurals.n_selected, count, count),
              modifier = Modifier.weight(1f),
            )
            Checkbox(
              checked = count == mutableQueueWindows.size && count > 0,
              onCheckedChange = {
                if (count == mutableQueueWindows.size) {
                  selection.clear()
                } else {
                  selection.clear()
                  mutableQueueWindows.forEach { selection.add(it.mediaItem.mediaId) }
                }
              },
            )
            IconButton(
              enabled = count > 0,
              onClick = {
                menuState.show {
                  SelectionMediaMetadataMenu(
                    songSelection = selectedSongs,
                    onDismiss = menuState::dismiss,
                    clearAction = onExitSelectionMode,
                    currentItems = selectedItems,
                  )
                }
              },
            ) {
              Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = null,
                tint = LocalContentColor.current,
              )
            }
          }
        }
      }

      Box(modifier = Modifier.weight(1f)) {
        LazyColumn(
          state = lazyListState,
          contentPadding =
            WindowInsets.systemBars
              .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
              .add(
                WindowInsets(
                  top = 8.dp,
                  bottom = ListItemHeight + 8.dp,
                ),
              )
              .asPaddingValues(),
          modifier = Modifier.fillMaxSize().nestedScroll(state.preUpPostDownNestedScrollConnection),
        ) {
          item(key = "queue_top_spacer") {
            Spacer(
              modifier = Modifier.animateContentSize().height(if (inSelectMode) 48.dp else 0.dp),
            )
          }

          itemsIndexed(
            items = mutableQueueWindows,
            key = { _, item -> item.uid.toString() },
          ) { index, window ->
            ReorderableItem(
              state = reorderableState,
              key = window.uid.toString(),
            ) {
              val currentItem by rememberUpdatedState(window)
              val isActive = window.uid == currentPlayingUid
              val dismissBoxState =
                rememberSwipeToDismissBoxState(
                  positionalThreshold = { totalDistance -> totalDistance },
                )

              var processedDismiss by remember { mutableStateOf(false) }
              LaunchedEffect(dismissBoxState.currentValue) {
                val dv = dismissBoxState.currentValue
                if (
                  !processedDismiss &&
                    !isListenTogetherGuest &&
                    (dv == SwipeToDismissBoxValue.StartToEnd ||
                      dv == SwipeToDismissBoxValue.EndToStart)
                ) {
                  processedDismiss = true
                  playerConnection.player.removeMediaItem(currentItem.firstPeriodIndex)
                  dismissJob?.cancel()
                  dismissJob = coroutineScope.launch {
                    val snackbarResult =
                      snackbarHostState.showSnackbar(
                        message = context.getString(R.string.removed_from_queue),
                        actionLabel = context.getString(R.string.undo),
                        duration = SnackbarDuration.Short,
                      )
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                      playerConnection.player.addMediaItem(currentItem.mediaItem)
                      playerConnection.player.moveMediaItem(
                        mutableQueueWindows.size,
                        currentItem.firstPeriodIndex,
                      )
                    }
                  }
                }
                if (dv == SwipeToDismissBoxValue.Settled) {
                  processedDismiss = false
                }
              }

              val onCheckedChange: (Boolean) -> Unit = {
                if (it) {
                  selection.add(window.mediaItem.mediaId)
                } else {
                  selection.remove(window.mediaItem.mediaId)
                }
              }

              val content: @Composable () -> Unit = {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  modifier = Modifier.animateItem(),
                ) {
                  MediaMetadataListItem(
                    mediaMetadata = window.mediaItem.metadata!!,
                    isSelected = false,
                    isActive = isActive,
                    isPlaying = isPlaying && isActive,
                    shape = listItemShape(index, mutableQueueWindows.size),
                    color =
                      if (isNothing) nothingTokens.surface1
                      else MaterialTheme.colorScheme.surfaceVariant,
                    verticalPadding = 0.dp,
                    trailingContent = {
                      if (inSelectMode) {
                        Checkbox(
                          checked = window.mediaItem.mediaId in selection,
                          onCheckedChange = onCheckedChange,
                        )
                      } else {
                        if (isNothing && isActive) {
                          Box(
                            modifier = Modifier.size(6.dp).clip(CircleShape).background(NothingRed),
                          )
                          Spacer(Modifier.width(4.dp))
                        }
                        if (!isListenTogetherGuest) {
                          IconButton(
                            onClick = {
                              menuState.show {
                                QueueMenu(
                                  mediaMetadata = window.mediaItem.metadata!!,
                                  navController = navController,
                                  playerBottomSheetState = playerBottomSheetState,
                                  onShowDetailsDialog = {
                                    window.mediaItem.mediaId.let {
                                      bottomSheetPageState.show { ShowMediaInfo(it) }
                                    }
                                  },
                                  onDismiss = menuState::dismiss,
                                )
                              }
                            },
                          ) {
                            Icon(
                              painter = painterResource(R.drawable.more_vert),
                              contentDescription = null,
                            )
                          }
                        }
                        if (!locked && !isListenTogetherGuest) {
                          Icon(
                            painter = painterResource(R.drawable.drag_handle),
                            contentDescription = null,
                            tint =
                              if (isNothing) nothingTokens.textSecondary
                              else LocalContentColor.current,
                            modifier = Modifier.draggableHandle().padding(12.dp),
                          )
                        }
                      }
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .combinedClickable(
                          onClick = {
                            if (inSelectMode) {
                              onCheckedChange(window.mediaItem.mediaId !in selection)
                            } else if (!isListenTogetherGuest) {
                              if (index == currentWindowIndex) {
                                if (isCasting) {
                                  if (castIsPlaying) {
                                    castHandler?.pause()
                                  } else {
                                    castHandler?.play()
                                  }
                                } else {
                                  playerConnection.togglePlayPause()
                                }
                              } else {
                                if (isCasting) {
                                  val mediaId = window.mediaItem.mediaId
                                  val navigated =
                                    castHandler?.navigateToMediaIfInQueue(mediaId) ?: false
                                  if (!navigated) {
                                    playerConnection.player.seekToDefaultPosition(
                                      window.firstPeriodIndex,
                                    )
                                  }
                                } else {
                                  playerConnection.player.seekToDefaultPosition(
                                    window.firstPeriodIndex,
                                  )
                                  playerConnection.player.playWhenReady = true
                                }
                              }
                            }
                          },
                          onLongClick = {
                            if (!inSelectMode) {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              inSelectMode = true
                              onCheckedChange(true)
                            }
                          },
                        ),
                  )
                }
              }

              if (locked) {
                content()
              } else {
                SwipeToDismissBox(
                  state = dismissBoxState,
                  backgroundContent = {},
                ) {
                  content()
                }
              }
            }
          }

          if (automix.isNotEmpty()) {
            item(key = "automix_divider") {
              if (isNothing) {
                NothingSectionHeader(
                  title = stringResource(R.string.similar_content),
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
              } else {
                Text(
                  text = stringResource(R.string.similar_content),
                  modifier = Modifier.padding(start = 16.dp),
                )
              }
            }

            itemsIndexed(
              items = automix,
              key = { _, it -> it.mediaId },
            ) { index, item ->
              Row(
                horizontalArrangement = Arrangement.Center,
              ) {
                MediaMetadataListItem(
                  mediaMetadata = item.metadata!!,
                  shape = listItemShape(index, automix.size),
                  color =
                    if (isNothing) nothingTokens.surface1
                    else MaterialTheme.colorScheme.surfaceVariant,
                  verticalPadding = 0.dp,
                  trailingContent = {
                    if (!isListenTogetherGuest) {
                      IconButton(
                        onClick = {
                          playerConnection.service.playNextAutomix(
                            item,
                            index,
                          )
                        },
                      ) {
                        Icon(
                          painter = painterResource(R.drawable.playlist_play),
                          contentDescription = null,
                        )
                      }
                      IconButton(
                        onClick = {
                          playerConnection.service.addToQueueAutomix(
                            item,
                            index,
                          )
                        },
                      ) {
                        Icon(
                          painter = painterResource(R.drawable.queue_music),
                          contentDescription = null,
                        )
                      }
                    }
                  },
                  modifier =
                    Modifier.fillMaxWidth()
                      .combinedClickable(
                        onClick = {},
                        onLongClick = {
                          menuState.show {
                            QueueMenu(
                              mediaMetadata = item.metadata!!,
                              navController = navController,
                              playerBottomSheetState = playerBottomSheetState,
                              onShowDetailsDialog = {
                                item.mediaId.let { bottomSheetPageState.show { ShowMediaInfo(it) } }
                              },
                              onDismiss = menuState::dismiss,
                            )
                          }
                        },
                      )
                      .animateItem(),
                )
              }
            }
          }
        }

        SnackbarHost(
          hostState = snackbarHostState,
          modifier =
            Modifier.padding(
                bottom =
                  ListItemHeight +
                    WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
              )
              .align(Alignment.BottomCenter),
        )
      }
    }
  }

  if (showCommentSheet) {
    CommentSheet(videoId = mediaMetadata?.id ?: "", onDismiss = { showCommentSheet = false })
  }

  if (showClearQueueDialog) {
    DefaultDialog(
      onDismiss = { showClearQueueDialog = false },
      icon = {
        Icon(
          painter = painterResource(R.drawable.clear_all),
          contentDescription = null,
          modifier = Modifier.size(24.dp),
        )
      },
      title = { Text(stringResource(R.string.clear_queue)) },
      buttons = {
        TextButton(onClick = { showClearQueueDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
        Spacer(Modifier.width(8.dp))
        Button(
          onClick = {
            showClearQueueDialog = false
            val clearedState = playerConnection.clearQueue()
            if (clearedState != null && clearedState.removedItems.isNotEmpty()) {
              dismissJob?.cancel()
              dismissJob = coroutineScope.launch {
                val snackbarResult =
                  snackbarHostState.showSnackbar(
                    message = context.getString(R.string.queue_cleared),
                    actionLabel = context.getString(R.string.undo),
                    duration = SnackbarDuration.Short,
                  )
                if (snackbarResult == SnackbarResult.ActionPerformed) {
                  playerConnection.restoreQueue(clearedState)
                }
              }
            }
          },
        ) {
          Text(stringResource(R.string.clear))
        }
      },
    ) {
      Text(
        text = stringResource(R.string.clear_queue_confirm),
        style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Composable
private fun PlayerQueueButton(
  icon: Int,
  onClick: () -> Unit,
  isActive: Boolean,
  enabled: Boolean = true,
  shape: androidx.compose.ui.graphics.Shape,
  modifier: Modifier = Modifier,
  text: String? = null,
  textButtonColor: Color,
  iconButtonColor: Color,
  iconSize: androidx.compose.ui.unit.Dp,
  textBackgroundColor: Color,
  playerBackground: PlayerBackgroundStyle,
) {
  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val buttonModifier = Modifier.clip(shape).clickable(enabled = enabled, onClick = onClick)

  val alphaFactor = if (enabled) 1f else 0.35f

  val appliedModifier =
    if (isNothing) {
      if (isActive) {
        modifier
          .then(
            buttonModifier
              .background(tokens.textPrimary)
              .border(width = 1.5.dp, color = NothingRed, shape = shape),
          )
          .alpha(alphaFactor)
      } else {
        modifier
          .then(
            buttonModifier
              .background(tokens.surface1)
              .border(width = 1.dp, color = tokens.border, shape = shape),
          )
          .alpha(alphaFactor)
      }
    } else if (isActive) {
      modifier.then(buttonModifier.background(textButtonColor)).alpha(alphaFactor)
    } else {
      modifier
        .then(
          buttonModifier.border(
            width = 1.dp,
            color = textButtonColor.copy(alpha = 0.3f),
            shape = shape,
          ),
        )
        .alpha(alphaFactor)
    }

  Box(modifier = appliedModifier, contentAlignment = Alignment.Center) {
    if (text != null) {
      Text(
        text = text,
        style = if (isNothing) NothingTextStyles.monoBadge else MaterialTheme.typography.labelSmall,
        color =
          if (isNothing) (if (isActive) tokens.canvas else tokens.textPrimary)
          else iconButtonColor.copy(alpha = if (enabled) 1f else 0.6f),
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().basicMarquee(),
      )
    } else {
      val baseTint =
        if (isNothing) {
          if (isActive) tokens.canvas else tokens.textPrimary
        } else if (isActive) {
          iconButtonColor
        } else {
          when (playerBackground) {
            PlayerBackgroundStyle.BLUR,
            PlayerBackgroundStyle.GRADIENT,
            PlayerBackgroundStyle.GLOW_ANIMATED,
            PlayerBackgroundStyle.APPLE_MUSIC,
            PlayerBackgroundStyle.LIVE_MESH,
            PlayerBackgroundStyle.LIQUID_GLASS -> Color.White
            PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
          }
        }
      val finalTint = if (enabled) baseTint else baseTint.copy(alpha = 0.5f)
      Icon(
        painter = painterResource(id = icon),
        contentDescription = null,
        modifier = Modifier.size(iconSize),
        tint = finalTint,
      )
    }
  }
}
