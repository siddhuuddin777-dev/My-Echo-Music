/** vivimusic Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package echo.music.iad1tya.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.crossfade
import echo.music.iad1tya.LocalListenTogetherManager
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.R
import echo.music.iad1tya.constants.SwipeSensitivityKey
import echo.music.iad1tya.constants.SwipeThumbnailKey
import echo.music.iad1tya.extensions.togglePlayPause
import echo.music.iad1tya.ui.component.NothingCircularProgressArtwork
import echo.music.iad1tya.ui.component.dynamicArtworkShadow
import echo.music.iad1tya.ui.component.rememberDominantArtworkColor
import echo.music.iad1tya.ui.theme.NothingTextStyles
import echo.music.iad1tya.ui.theme.isNothingTheme
import echo.music.iad1tya.ui.theme.nothing
import echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode
import echo.music.iad1tya.utils.rememberPreference
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Compact now playing controls docked inside the floating tab bar, mirroring the iOS 26 Apple Music
 * accessory: a wide pill above the tabs when the bar is expanded, and a slim strip between the tab
 * pill and the search tab when inline.
 *
 * Swiping the artwork/title area horizontally changes the song, honoring the same swipe preferences
 * and thresholds as [MiniPlayer]. Tapping the row invokes [onClick] (which opens the full player).
 */
@Composable
fun FloatingMiniPlayer(
  isInline: Boolean,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  progress: Float? = null,
) {
  val playerConnection = LocalPlayerConnection.current ?: return
  val haptics = LocalHapticFeedback.current
  val localMediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
  val isLanRemote by playerConnection.lanSync.isRemoteControlling.collectAsStateWithLifecycle()
  val lanRemoteMediaMetadata by
    playerConnection.lanSync.remoteMediaMetadata.collectAsStateWithLifecycle()
  val lanRemotePlaying by playerConnection.lanSync.remotePlaying.collectAsStateWithLifecycle()
  val mediaMetadata =
    if (isLanRemote) (lanRemoteMediaMetadata ?: localMediaMetadata) else localMediaMetadata
  val localIsPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
  val isPlaying = if (isLanRemote) lanRemotePlaying else localIsPlaying

  val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.73f)
  val swipeThumbnailPref by rememberPreference(SwipeThumbnailKey, true)
  val listenTogetherManager = LocalListenTogetherManager.current
  val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
  val swipeEnabled = swipeThumbnailPref && !isListenTogetherGuest

  val layoutDirection = LocalLayoutDirection.current
  val coroutineScope = rememberCoroutineScope()

  val offsetXAnimatable = remember { Animatable(0f) }
  var dragStartTime by remember { mutableLongStateOf(0L) }
  var totalDragDistance by remember { mutableFloatStateOf(0f) }
  val animationSpec = remember {
    spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
  }
  val autoSwipeThreshold =
    remember(swipeSensitivity) {
      (600 / (1f + exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
    }

  val artSize = if (isInline) 32.dp else 44.dp
  val artCornerRadius = if (isInline) 9.dp else 12.dp
  val controlSize = if (isInline) 32.dp else 40.dp

  val currentItem = playerConnection.player.currentMediaItem
  val resolvedTitle =
    mediaMetadata?.title?.takeIf { it.isNotBlank() }
      ?: currentItem?.mediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
      ?: currentItem?.mediaMetadata?.displayTitle?.toString()?.takeIf { it.isNotBlank() }
      ?: ""

  val resolvedArtist =
    mediaMetadata?.artists?.joinToString { it.name }?.takeIf { it.isNotBlank() }
      ?: currentItem?.mediaMetadata?.artist?.toString()?.takeIf { it.isNotBlank() }
      ?: currentItem?.mediaMetadata?.albumArtist?.toString()?.takeIf { it.isNotBlank() }
      ?: ""

  val resolvedArtwork =
    mediaMetadata?.thumbnailUrl?.takeIf { it.isNotBlank() }
      ?: currentItem?.mediaMetadata?.artworkUri?.toString()
      ?: currentItem?.mediaMetadata?.extras?.getString("artwork_uri")

  val effectiveContentColor =
    if (contentColor.isSpecified && contentColor != Color.Transparent) {
      contentColor
    } else {
      if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White
    }

  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = echo.music.iad1tya.ui.utils.LocalReducedMotion.current
  val isAppInForeground = echo.music.iad1tya.ui.utils.LocalIsAppInForeground.current
  val pressInteractionSource = remember { MutableInteractionSource() }
  val isPressed by pressInteractionSource.collectIsPressedAsState()
  val pressScale by
    animateFloatAsState(
      targetValue = if (!reducedMotion && isAppInForeground && isPressed) 0.97f else 1f,
      animationSpec =
        echo.music.iad1tya.ui.theme.MotionTokens.snappyFloat(
          reducedMotion = reducedMotion || !isAppInForeground,
        ),
      label = "accessoryPressScale",
    )

  val hairlineDominantColor by
    rememberDominantArtworkColor(
      artworkUrl = resolvedArtwork,
      fallbackColor = ColorOS17Tokens.LuminousAccent,
      enabled = !MaterialTheme.isNothingTheme,
    )
  var hairlinePolledProgress by remember(mediaMetadata?.id) { mutableFloatStateOf(0f) }
  LaunchedEffect(progress, isPlaying, isAppInForeground, isPowerSaveMode, mediaMetadata?.id) {
    if (progress != null) return@LaunchedEffect
    val durInit = playerConnection.player.duration
    val posInit = playerConnection.player.currentPosition
    hairlinePolledProgress =
      if (durInit > 0L) (posInit.toFloat() / durInit.toFloat()).coerceIn(0f, 1f) else 0f
    if (!isPlaying || !isAppInForeground || isPowerSaveMode) return@LaunchedEffect
    while (isActive) {
      val dur = playerConnection.player.duration
      val pos = playerConnection.player.currentPosition
      hairlinePolledProgress =
        if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
      delay(250L)
    }
  }
  val hairlineProgress = (progress ?: hairlinePolledProgress).coerceIn(0f, 1f)
  val hairlineColor =
    if (isPowerSaveMode) {
      effectiveContentColor.copy(alpha = 0.7f)
    } else {
      lerp(hairlineDominantColor, Color.White, 0.35f).copy(alpha = 0.85f)
    }
  val showHairline = !MaterialTheme.isNothingTheme && !isInline

  // Same structure as MiniPlayer: the drag detector sits on the outermost
  // container so the whole accessory is swipeable, and the entire content row
  // slides with the drag.
  Box(
    contentAlignment = Alignment.CenterStart,
    modifier =
      Modifier.graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .then(modifier)
        .clipToBounds()
        .drawWithContent {
          drawContent()
          if (showHairline) {
            val h = 2.dp.toPx()
            val inset = 16.dp.toPx()
            val trackW = (size.width - inset * 2f).coerceAtLeast(0f)
            val y = size.height - h - 1.dp.toPx()
            val corner = CornerRadius(h * 0.5f, h * 0.5f)
            drawRoundRect(
              color = effectiveContentColor.copy(alpha = 0.12f),
              topLeft = Offset(inset, y),
              size = Size(trackW, h),
              cornerRadius = corner,
            )
            if (hairlineProgress > 0.002f) {
              drawRoundRect(
                color = hairlineColor,
                topLeft = Offset(inset, y),
                size = Size(trackW * hairlineProgress, h),
                cornerRadius = corner,
              )
            }
          }
        }
        .then(
          if (swipeEnabled) {
            Modifier.pointerInput(Unit) {
              detectHorizontalDragGestures(
                onDragStart = {
                  dragStartTime = System.currentTimeMillis()
                  totalDragDistance = 0f
                },
                onDragCancel = {
                  coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                },
                onHorizontalDrag = { _, dragAmount ->
                  val adjustedDragAmount =
                    if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                  val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                  val canSkipNext = playerConnection.player.nextMediaItemIndex != -1
                  val tryingToSwipeRight = adjustedDragAmount > 0
                  val tryingToSwipeLeft = adjustedDragAmount < 0
                  val allowLeft = tryingToSwipeLeft && canSkipNext
                  val allowRight = tryingToSwipeRight && canSkipPrevious

                  val canReturnToCenter =
                    (tryingToSwipeRight && !canSkipPrevious && offsetXAnimatable.value < 0) ||
                      (tryingToSwipeLeft && !canSkipNext && offsetXAnimatable.value > 0)

                  if (allowLeft || allowRight || canReturnToCenter) {
                    totalDragDistance += abs(adjustedDragAmount)
                    coroutineScope.launch {
                      offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                    }
                  }
                },
                onDragEnd = {
                  val dragDuration = System.currentTimeMillis() - dragStartTime
                  val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                  val currentOffset = offsetXAnimatable.value
                  val minDistanceThreshold = 50f
                  val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f
                  val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                  val canSkipNext = playerConnection.player.nextMediaItemIndex != -1

                  val shouldChangeSong =
                    (abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                      (abs(currentOffset) > autoSwipeThreshold)

                  if (shouldChangeSong) {
                    if (currentOffset > 0 && (canSkipPrevious || isLanRemote)) {
                      haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                      playerConnection.seekToPrevious()
                    } else if (currentOffset <= 0 && (canSkipNext || isLanRemote)) {
                      haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                      playerConnection.seekToNext()
                    }
                  }
                  coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                },
              )
            }
          } else {
            Modifier
          },
        ),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier.fillMaxWidth()
          .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
          .clickable(
            interactionSource = pressInteractionSource,
            indication = null,
            onClick = onClick,
          )
          .padding(
            horizontal = if (isInline) 8.dp else if (MaterialTheme.isNothingTheme) 8.dp else 12.dp,
            vertical = if (isInline) 4.dp else if (MaterialTheme.isNothingTheme) 6.dp else 8.dp,
          ),
    ) {
      val isNothing = MaterialTheme.isNothingTheme
      val tokens = MaterialTheme.nothing
      if (isNothing && !isInline) {
        var polledProgress by remember(mediaMetadata?.id) { mutableFloatStateOf(0f) }
        LaunchedEffect(progress, isPlaying, isAppInForeground, mediaMetadata?.id) {
          if (progress != null) return@LaunchedEffect
          val durInit = playerConnection.player.duration
          val posInit = playerConnection.player.currentPosition
          polledProgress =
            if (durInit > 0L) (posInit.toFloat() / durInit.toFloat()).coerceIn(0f, 1f) else 0f
          if (!isPlaying || !isAppInForeground) return@LaunchedEffect
          while (isActive) {
            val dur = playerConnection.player.duration
            val pos = playerConnection.player.currentPosition
            polledProgress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
            delay(300L)
          }
        }
        val ringProgress = (progress ?: polledProgress).coerceIn(0f, 1f)
        NothingCircularProgressArtwork(
          progress = ringProgress,
          thumbnailUrl = resolvedArtwork,
          outerSize = 48.dp,
          artworkSize = 36.dp,
        )
      } else {
        val context = androidx.compose.ui.platform.LocalContext.current
        val artworkRequest =
          remember(context, resolvedArtwork, reducedMotion) {
            coil3.request.ImageRequest.Builder(context)
              .data(resolvedArtwork)
              .size(160, 160)
              .crossfade(if (reducedMotion) 0 else 200)
              .build()
          }
        val dominantArtColor by
          rememberDominantArtworkColor(
            artworkUrl = resolvedArtwork,
            fallbackColor = Color.Transparent,
            enabled = !isNothing,
          )
        val miniArtShape = if (isNothing) CircleShape else RoundedCornerShape(artCornerRadius)
        val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
        AsyncImage(
          model = artworkRequest,
          placeholder = painterResource(R.drawable.music_note),
          error = painterResource(R.drawable.music_note),
          fallback = painterResource(R.drawable.music_note),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(artSize)
              .then(
                if (!isNothing) {
                  Modifier.dynamicArtworkShadow(
                    tintColor = dominantArtColor,
                    isPlaying = isPlaying,
                    shape = miniArtShape,
                    isMini = true,
                    isDarkSurface = isDarkSurface,
                  )
                } else {
                  Modifier
                },
              )
              .clip(miniArtShape)
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        )
      }

      Spacer(Modifier.width(if (isInline) 8.dp else if (isNothing) 14.dp else 12.dp))

      if (isInline) {
        Text(
          text = resolvedTitle,
          style =
            if (isNothing) NothingTextStyles.trackTitle.copy(fontSize = 13.sp)
            else
              MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp,
              ),
          color = effectiveContentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      } else {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = resolvedTitle,
            style =
              if (isNothing) {
                NothingTextStyles.trackTitle.copy(
                  fontSize = 15.5.sp,
                  lineHeight = 19.sp,
                  fontWeight = FontWeight.Medium,
                )
              } else {
                MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  letterSpacing = (-0.15).sp,
                )
              },
            color = effectiveContentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (resolvedArtist.isNotBlank()) {
            if (isNothing) {
              Spacer(Modifier.height(3.dp))
            }
            Text(
              text = resolvedArtist,
              style =
                if (isNothing) NothingTextStyles.meta.copy(fontSize = 12.5.sp, lineHeight = 16.sp)
                else MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.sp),
              color =
                if (isNothing) tokens.textSecondary else effectiveContentColor.copy(alpha = 0.68f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (isNothing) {
        if (!isInline) {
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
              playerConnection.seekToPrevious()
            },
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.skip_previous),
              contentDescription = null,
              tint = effectiveContentColor,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(6.dp))
        }
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(if (isInline) controlSize else 44.dp)
              .clip(CircleShape)
              .background(tokens.textPrimary)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                playerConnection.togglePlayPause()
              },
        ) {
          androidx.compose.animation.AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
              echo.music.iad1tya.ui.theme.MotionTokens.stateIconTransition(reducedMotion)
            },
            label = "floatingMiniNothingPlayPause",
          ) { playing ->
            Icon(
              painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
              contentDescription = null,
              tint = tokens.canvas,
              modifier = Modifier.size(if (isInline) 18.dp else 22.dp),
            )
          }
        }
        if (!isInline) {
          Spacer(Modifier.width(6.dp))
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
              playerConnection.seekToNext()
            },
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.skip_next),
              contentDescription = null,
              tint = effectiveContentColor,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      } else {
        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            playerConnection.togglePlayPause()
          },
          modifier = Modifier.size(controlSize),
        ) {
          androidx.compose.animation.AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
              echo.music.iad1tya.ui.theme.MotionTokens.stateIconTransition(reducedMotion)
            },
            label = "floatingMiniPlayPause",
          ) { playing ->
            Icon(
              painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
              contentDescription = null,
              tint = effectiveContentColor,
            )
          }
        }

        if (!isInline) {
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
              playerConnection.seekToNext()
            },
            modifier = Modifier.size(controlSize),
          ) {
            Icon(
              painter = painterResource(R.drawable.skip_next),
              contentDescription = null,
              tint = effectiveContentColor,
            )
          }
        }
      }
    }
  }
}
