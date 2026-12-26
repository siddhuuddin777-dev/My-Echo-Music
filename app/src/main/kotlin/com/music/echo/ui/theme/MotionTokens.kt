package echo.music.iad1tya.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.utils.LocalIsAppInForeground
import echo.music.iad1tya.ui.utils.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Pure-Kotlin snapshot of scroll-linked header parallax values, applied inside `graphicsLayer` so
 * scrolling never triggers relayout or recomposition.
 */
@Immutable
data class HeaderParallaxValues(
  val translationYPx: Float,
  val scale: Float,
  val alpha: Float,
)

/**
 * Single source of truth for My Echo Music's Apple Music / Liquid Glass 120Hz motion language.
 *
 * Every animation helper honors [LocalReducedMotion] (Battery Saver + Android "Remove animations")
 * and keeps frame-by-frame motion inside GPU-composited `graphicsLayer` transforms.
 */
object MotionTokens {
  // Core shared spring physics
  const val SNAPPY_DAMPING = 0.85f
  const val SNAPPY_STIFFNESS = Spring.StiffnessMedium // 1500f

  const val FLUID_SHEET_DAMPING = 0.82f
  const val FLUID_SHEET_STIFFNESS = Spring.StiffnessMediumLow // 400f

  const val GENTLE_SETTLE_DAMPING = 0.90f
  const val GENTLE_SETTLE_STIFFNESS = Spring.StiffnessLow // 200f

  // Timing & distance tokens
  const val NAV_SLIDE_DP = 16f
  const val NAV_FADE_MS = 220
  const val REDUCED_FADE_MS = 80
  const val ENTRANCE_TRANSLATION_DP = 12f
  const val ENTRANCE_STEP_DELAY_MS = 24
  const val ENTRANCE_MAX_STAGGER_INDEX = 5
  const val ENTRANCE_FADE_MS = 200
  const val PRESS_SCALE_CARD = 0.97f
  const val PRESS_SCALE_CONTROL = 0.96f

  /** Snappy spring for taps, pills, toggles, and tab switches. */
  fun snappyFloat(reducedMotion: Boolean = false): AnimationSpec<Float> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = SNAPPY_DAMPING, stiffness = SNAPPY_STIFFNESS)

  fun snappyDp(reducedMotion: Boolean = false): AnimationSpec<Dp> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = SNAPPY_DAMPING, stiffness = SNAPPY_STIFFNESS)

  fun snappyIntOffset(reducedMotion: Boolean = false): AnimationSpec<IntOffset> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = SNAPPY_DAMPING, stiffness = SNAPPY_STIFFNESS)

  fun snappyColor(reducedMotion: Boolean = false): AnimationSpec<Color> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = SNAPPY_DAMPING, stiffness = SNAPPY_STIFFNESS)

  /** Fluid sheet spring for MiniPlayer expand/collapse, bottom sheets, and modals. */
  fun fluidSheetFloat(reducedMotion: Boolean = false): AnimationSpec<Float> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = FLUID_SHEET_DAMPING, stiffness = FLUID_SHEET_STIFFNESS)

  fun fluidSheetDp(reducedMotion: Boolean = false): AnimationSpec<Dp> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = FLUID_SHEET_DAMPING, stiffness = FLUID_SHEET_STIFFNESS)

  fun fluidSheetIntOffset(reducedMotion: Boolean = false): AnimationSpec<IntOffset> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = FLUID_SHEET_DAMPING, stiffness = FLUID_SHEET_STIFFNESS)

  /** Gentle settle spring for album-art scaling, lyrics scrolling, and ambient transitions. */
  fun gentleFloat(reducedMotion: Boolean = false): AnimationSpec<Float> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = GENTLE_SETTLE_DAMPING, stiffness = GENTLE_SETTLE_STIFFNESS)

  fun gentleDp(reducedMotion: Boolean = false): AnimationSpec<Dp> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = GENTLE_SETTLE_DAMPING, stiffness = GENTLE_SETTLE_STIFFNESS)

  fun gentleColor(reducedMotion: Boolean = false): AnimationSpec<Color> =
    if (reducedMotion) snap()
    else SpringSpec(dampingRatio = GENTLE_SETTLE_DAMPING, stiffness = GENTLE_SETTLE_STIFFNESS)

  /** Horizontal screen transition (tiny 16dp slide + crisp fade) or minimal 80ms fade when reduced. */
  fun navEnter(
    forward: Boolean,
    slidePx: Int,
    reducedMotion: Boolean = false,
  ): EnterTransition {
    if (reducedMotion) {
      return fadeIn(tween(durationMillis = REDUCED_FADE_MS))
    }
    val offset = if (forward) slidePx else -slidePx
    return slideInHorizontally(
      animationSpec = spring(dampingRatio = SNAPPY_DAMPING, stiffness = FLUID_SHEET_STIFFNESS),
      initialOffsetX = { offset },
    ) + fadeIn(animationSpec = tween(durationMillis = NAV_FADE_MS))
  }

  fun navExit(
    forward: Boolean,
    slidePx: Int,
    reducedMotion: Boolean = false,
  ): ExitTransition {
    if (reducedMotion) {
      return fadeOut(tween(durationMillis = REDUCED_FADE_MS))
    }
    val offset = if (forward) -slidePx else slidePx
    return slideOutHorizontally(
      animationSpec = spring(dampingRatio = SNAPPY_DAMPING, stiffness = FLUID_SHEET_STIFFNESS),
      targetOffsetX = { offset },
    ) + fadeOut(animationSpec = tween(durationMillis = NAV_FADE_MS - 40))
  }

  /** Clean scale + crossfade morph for state icons (Play/Pause, Shuffle, Repeat, Glyph toggle). */
  fun stateIconTransition(reducedMotion: Boolean = false): ContentTransform {
    if (reducedMotion) {
      return fadeIn(tween(REDUCED_FADE_MS)) togetherWith fadeOut(tween(REDUCED_FADE_MS))
    }
    return (scaleIn(
      initialScale = 0.80f,
      animationSpec = spring(dampingRatio = SNAPPY_DAMPING, stiffness = SNAPPY_STIFFNESS),
    ) + fadeIn(tween(durationMillis = 140))) togetherWith
      (scaleOut(
        targetScale = 0.80f,
        animationSpec = spring(dampingRatio = SNAPPY_DAMPING, stiffness = SNAPPY_STIFFNESS),
      ) + fadeOut(tween(durationMillis = 110)))
  }

  /**
   * Computes capped stagger delay for initial list/carousel item entrances so scrolling never feels
   * sluggish (max 6 items staggered at 24ms each = 120ms ceiling).
   */
  fun computeEntranceDelayMs(index: Int): Int {
    val clamped = index.coerceIn(0, ENTRANCE_MAX_STAGGER_INDEX)
    return clamped * ENTRANCE_STEP_DELAY_MS
  }

  /**
   * Computes subtle scroll-linked parallax/collapse values for large album/artist/playlist headers.
   * Returns static identity values when [reducedMotion] is enabled.
   */
  fun computeHeaderParallax(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffsetPx: Int,
    baseOffsetYPx: Float,
    maxCollapsePx: Float,
    reducedMotion: Boolean,
  ): HeaderParallaxValues {
    if (reducedMotion || maxCollapsePx <= 0f) {
      return HeaderParallaxValues(translationYPx = baseOffsetYPx, scale = 1f, alpha = 1f)
    }
    val rawScroll =
      if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffsetPx.toFloat().coerceAtLeast(0f)
      else maxCollapsePx
    val progress = (rawScroll / maxCollapsePx).coerceIn(0f, 1f)
    return HeaderParallaxValues(
      translationYPx = baseOffsetYPx - (rawScroll * 0.25f).coerceAtMost(maxCollapsePx * 0.35f),
      scale = 1f - 0.04f * progress,
      alpha = 1f - 0.62f * progress,
    )
  }
}

/**
 * Fast staggered entrance (fade + slight upward `translationY`) executed purely inside
 * `graphicsLayer` with zero relayout. Automatically skipped during fast flings, backgrounding,
 * Battery Saver, or system "Remove animations".
 */
@Composable
fun Modifier.motionEntrance(
  index: Int,
  isScrolling: Boolean = false,
  enabled: Boolean = true,
): Modifier {
  val reducedMotion = LocalReducedMotion.current
  val isAppInForeground = LocalIsAppInForeground.current
  val shouldSkipNow = !enabled || reducedMotion || !isAppInForeground || isScrolling

  var visible by remember { mutableStateOf(shouldSkipNow) }
  LaunchedEffect(shouldSkipNow) {
    if (shouldSkipNow) {
      visible = true
    } else if (!visible) {
      val delayMs = MotionTokens.computeEntranceDelayMs(index)
      if (delayMs > 0) delay(delayMs.toLong())
      visible = true
    }
  }

  if (reducedMotion || !enabled) return this

  val alpha by
    animateFloatAsState(
      targetValue = if (visible) 1f else 0f,
      animationSpec =
        if (isAppInForeground && !isScrolling) tween(durationMillis = MotionTokens.ENTRANCE_FADE_MS)
        else snap(),
      label = "motionEntranceAlpha",
    )
  val progress by
    animateFloatAsState(
      targetValue = if (visible) 1f else 0f,
      animationSpec =
        if (isAppInForeground && !isScrolling) MotionTokens.gentleFloat(reducedMotion = false)
        else snap(),
      label = "motionEntranceOffset",
    )

  return this.graphicsLayer {
    this.alpha = alpha
    translationY = (1f - progress) * MotionTokens.ENTRANCE_TRANSLATION_DP.dp.toPx()
  }
}

/**
 * Subtle GPU-only scroll-linked parallax and collapse for large album/artist/playlist headers.
 * Reads [lazyListState] exclusively inside `graphicsLayer` so scrolling causes zero recomposition
 * or relayout.
 */
@Composable
fun Modifier.headerParallax(
  lazyListState: LazyListState,
  baseOffsetYPx: Float,
  maxCollapseDp: Dp = 280.dp,
): Modifier {
  val reducedMotion = LocalReducedMotion.current
  return this.graphicsLayer {
    val values =
      MotionTokens.computeHeaderParallax(
        firstVisibleItemIndex = lazyListState.firstVisibleItemIndex,
        firstVisibleItemScrollOffsetPx = lazyListState.firstVisibleItemScrollOffset,
        baseOffsetYPx = baseOffsetYPx,
        maxCollapsePx = maxCollapseDp.toPx(),
        reducedMotion = reducedMotion,
      )
    translationY = values.translationYPx
    scaleX = values.scale
    scaleY = values.scale
    alpha = values.alpha
  }
}
