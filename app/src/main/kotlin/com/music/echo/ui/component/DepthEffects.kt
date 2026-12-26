package echo.music.iad1tya.ui.component

import android.os.Build
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import echo.music.iad1tya.ui.theme.MotionTokens
import echo.music.iad1tya.ui.utils.LocalIsAppInForeground
import echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode
import echo.music.iad1tya.ui.utils.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure-Kotlin snapshot of the multi-layered ambient shadow parameters for album artwork.
 * Kept framework-free so shadow ranges and Battery Saver disabling can be unit tested directly.
 */
@Immutable
data class DynamicShadowMetrics(
  val elevationDp: Float,
  val outerScale: Float,
  val outerOffsetYDp: Float,
  val outerAlpha: Float,
  val midScale: Float,
  val midOffsetYDp: Float,
  val midAlpha: Float,
  val contactAmbientAlpha: Float,
  val contactSpotAlpha: Float,
)

/**
 * Computes restrained, physical multi-layered shadow metrics for Now Playing or MiniPlayer artwork.
 * Always zeroes out every layer when [powerSaveMode] is active so AMOLED surfaces stay flat.
 */
fun computeDynamicShadowMetrics(
  isPlaying: Boolean,
  isMini: Boolean,
  isDarkSurface: Boolean,
  powerSaveMode: Boolean,
): DynamicShadowMetrics {
  if (powerSaveMode) {
    return DynamicShadowMetrics(
      elevationDp = 0f,
      outerScale = 1f,
      outerOffsetYDp = 0f,
      outerAlpha = 0f,
      midScale = 1f,
      midOffsetYDp = 0f,
      midAlpha = 0f,
      contactAmbientAlpha = 0f,
      contactSpotAlpha = 0f,
    )
  }

  return if (isMini) {
    if (isPlaying) {
      DynamicShadowMetrics(
        elevationDp = 8f,
        outerScale = 1.28f,
        outerOffsetYDp = 3f,
        outerAlpha = if (isDarkSurface) 0.24f else 0.26f,
        midScale = 1.12f,
        midOffsetYDp = 2f,
        midAlpha = if (isDarkSurface) 0.16f else 0.18f,
        contactAmbientAlpha = if (isDarkSurface) 0.26f else 0.24f,
        contactSpotAlpha = if (isDarkSurface) 0.30f else 0.28f,
      )
    } else {
      DynamicShadowMetrics(
        elevationDp = 3f,
        outerScale = 1.08f,
        outerOffsetYDp = 1f,
        outerAlpha = if (isDarkSurface) 0.10f else 0.12f,
        midScale = 1.02f,
        midOffsetYDp = 0.5f,
        midAlpha = if (isDarkSurface) 0.06f else 0.08f,
        contactAmbientAlpha = if (isDarkSurface) 0.12f else 0.14f,
        contactSpotAlpha = if (isDarkSurface) 0.14f else 0.16f,
      )
    }
  } else {
    if (isPlaying) {
      DynamicShadowMetrics(
        elevationDp = 22f,
        outerScale = 1.38f,
        outerOffsetYDp = 14f,
        outerAlpha = if (isDarkSurface) 0.26f else 0.28f,
        midScale = 1.14f,
        midOffsetYDp = 7f,
        midAlpha = if (isDarkSurface) 0.18f else 0.20f,
        contactAmbientAlpha = if (isDarkSurface) 0.28f else 0.26f,
        contactSpotAlpha = if (isDarkSurface) 0.34f else 0.32f,
      )
    } else {
      DynamicShadowMetrics(
        elevationDp = 6f,
        outerScale = 1.08f,
        outerOffsetYDp = 4f,
        outerAlpha = if (isDarkSurface) 0.11f else 0.13f,
        midScale = 1.01f,
        midOffsetYDp = 2f,
        midAlpha = if (isDarkSurface) 0.07f else 0.09f,
        contactAmbientAlpha = if (isDarkSurface) 0.14f else 0.15f,
        contactSpotAlpha = if (isDarkSurface) 0.16f else 0.18f,
      )
    }
  }
}

/**
 * Normalizes an extracted artwork RGB swatch into a velvety shadow tint that never reads neon or
 * washed out on either `#000000` AMOLED or light surfaces.
 */
fun clampShadowTintRgb(rgb: Int): Int {
  var r = ((rgb shr 16) and 0xFF) / 255f
  var g = ((rgb shr 8) and 0xFF) / 255f
  var b = (rgb and 0xFF) / 255f

  val maxC = maxOf(r, g, b)
  val minC = minOf(r, g, b)
  val delta = maxC - minC

  var l = (maxC + minC) * 0.5f
  var s =
    if (delta == 0f) {
      0f
    } else {
      delta / (1f - kotlin.math.abs(2f * l - 1f))
    }

  val h =
    when {
      delta == 0f -> 0f
      maxC == r -> (((g - b) / delta) % 6f + 6f) % 6f
      maxC == g -> ((b - r) / delta) + 2f
      else -> ((r - g) / delta) + 4f
    }

  // Keep hue faithful while taming extreme saturation and luminance so the halo reads as ambient
  // light cast by physical artwork rather than a glowing neon aura.
  s = s.coerceAtMost(0.72f)
  l = l.coerceIn(0.24f, 0.56f)

  val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
  val x = c * (1f - kotlin.math.abs((h % 2f) - 1f))
  val m = l - c * 0.5f

  val (nr, ng, nb) =
    when {
      h < 1f -> Triple(c, x, 0f)
      h < 2f -> Triple(x, c, 0f)
      h < 3f -> Triple(0f, c, x)
      h < 4f -> Triple(0f, x, c)
      h < 5f -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }

  r = (nr + m).coerceIn(0f, 1f)
  g = (ng + m).coerceIn(0f, 1f)
  b = (nb + m).coerceIn(0f, 1f)

  val ri = (r * 255f + 0.5f).toInt().coerceIn(0, 255)
  val gi = (g * 255f + 0.5f).toInt().coerceIn(0, 255)
  val bi = (b * 255f + 0.5f).toInt().coerceIn(0, 255)
  return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
}

private val dominantShadowColorCache = LruCache<String, Int>(48)

/**
 * Extracts and caches a downsampled dominant shadow tint from [artworkUrl].
 * Skips image decoding entirely when [LocalIsPowerSaveMode] is active or [enabled] is false.
 */
@Composable
fun rememberDominantArtworkColor(
  artworkUrl: String?,
  fallbackColor: Color = Color.Transparent,
  enabled: Boolean = true,
): State<Color> {
  val context = LocalContext.current
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val state = remember { mutableStateOf(fallbackColor) }

  LaunchedEffect(artworkUrl, isPowerSaveMode, enabled, fallbackColor) {
    if (!enabled || isPowerSaveMode || artworkUrl.isNullOrBlank()) {
      state.value = fallbackColor
      return@LaunchedEffect
    }

    dominantShadowColorCache.get(artworkUrl)?.let { cachedRgb ->
      state.value = Color(cachedRgb)
      return@LaunchedEffect
    }

    val extracted =
      withContext(Dispatchers.IO) {
        val request =
          ImageRequest.Builder(context)
            .data(artworkUrl)
            .size(48, 48)
            .allowHardware(false)
            .memoryCacheKey("depth_tint_$artworkUrl")
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()

        val result = runCatching { context.imageLoader.execute(request) }.getOrNull() ?: return@withContext null
        val bitmap = result.image?.toBitmap() ?: return@withContext null
        val palette =
          withContext(Dispatchers.Default) {
            runCatching { Palette.from(bitmap).maximumColorCount(8).generate() }.getOrNull()
          } ?: return@withContext null

        val swatch =
          palette.vibrantSwatch
            ?: palette.lightVibrantSwatch
            ?: palette.darkVibrantSwatch
            ?: palette.dominantSwatch
            ?: palette.mutedSwatch
            ?: return@withContext null

        clampShadowTintRgb(swatch.rgb)
      }

    if (extracted != null) {
      dominantShadowColorCache.put(artworkUrl, extracted)
      state.value = Color(extracted)
    } else {
      state.value = fallbackColor
    }
  }

  return state
}

/**
 * Renders a soft multi-layered ambient shadow behind album artwork tinted from [tintColor].
 * Expands and softens via spring motion when [isPlaying] is true and contracts when paused.
 * Drops straight to flat zero-elevation when [LocalIsPowerSaveMode] is active, and snaps instead
 * of animating when [LocalIsAppInForeground] is false.
 */
@Composable
fun Modifier.dynamicArtworkShadow(
  tintColor: Color,
  isPlaying: Boolean,
  shape: Shape,
  isMini: Boolean = false,
  isDarkSurface: Boolean = true,
): Modifier {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = LocalReducedMotion.current
  val isAppInForeground = LocalIsAppInForeground.current
  if (isPowerSaveMode) return this

  val metrics =
    computeDynamicShadowMetrics(
      isPlaying = isPlaying,
      isMini = isMini,
      isDarkSurface = isDarkSurface,
      powerSaveMode = false,
    )

  val hasTint = tintColor != Color.Transparent && tintColor.alpha > 0f
  val targetTint = if (hasTint) tintColor.copy(alpha = 1f) else Color.Black

  val shouldSnap = reducedMotion || !isAppInForeground
  val motionSpecDp = MotionTokens.gentleDp(reducedMotion = shouldSnap)
  val motionSpecFloat = MotionTokens.gentleFloat(reducedMotion = shouldSnap)
  val tintSpec = MotionTokens.gentleColor(reducedMotion = shouldSnap)

  val animatedTint by
    animateColorAsState(
      targetValue = targetTint,
      animationSpec = tintSpec,
      label = "artworkShadowTint",
    )
  val animatedElevation by
    animateDpAsState(
      targetValue = metrics.elevationDp.dp,
      animationSpec = motionSpecDp,
      label = "artworkShadowElevation",
    )
  val animatedOuterScale by
    animateFloatAsState(
      targetValue = metrics.outerScale,
      animationSpec = motionSpecFloat,
      label = "artworkShadowOuterScale",
    )
  val animatedOuterOffsetY by
    animateDpAsState(
      targetValue = metrics.outerOffsetYDp.dp,
      animationSpec = motionSpecDp,
      label = "artworkShadowOuterOffset",
    )
  val animatedOuterAlpha by
    animateFloatAsState(
      targetValue = metrics.outerAlpha,
      animationSpec = motionSpecFloat,
      label = "artworkShadowOuterAlpha",
    )
  val animatedMidScale by
    animateFloatAsState(
      targetValue = metrics.midScale,
      animationSpec = motionSpecFloat,
      label = "artworkShadowMidScale",
    )
  val animatedMidOffsetY by
    animateDpAsState(
      targetValue = metrics.midOffsetYDp.dp,
      animationSpec = motionSpecDp,
      label = "artworkShadowMidOffset",
    )
  val animatedMidAlpha by
    animateFloatAsState(
      targetValue = metrics.midAlpha,
      animationSpec = motionSpecFloat,
      label = "artworkShadowMidAlpha",
    )
  val animatedContactAmbientAlpha by
    animateFloatAsState(
      targetValue = metrics.contactAmbientAlpha,
      animationSpec = motionSpecFloat,
      label = "artworkContactAmbientAlpha",
    )
  val animatedContactSpotAlpha by
    animateFloatAsState(
      targetValue = metrics.contactSpotAlpha,
      animationSpec = motionSpecFloat,
      label = "artworkContactSpotAlpha",
    )

  return this.drawBehind {
      val maxDim = size.maxDimension
      if (maxDim <= 0f) return@drawBehind
      val centerX = size.width * 0.5f
      val centerY = size.height * 0.5f

      if (hasTint && animatedOuterAlpha > 0.005f) {
        val outerRadius = (maxDim * 0.5f) * animatedOuterScale
        val outerCenter = Offset(centerX, centerY + animatedOuterOffsetY.toPx())
        drawCircle(
          brush =
            Brush.radialGradient(
              0.0f to animatedTint.copy(alpha = animatedOuterAlpha),
              0.52f to animatedTint.copy(alpha = animatedOuterAlpha * 0.42f),
              1.0f to Color.Transparent,
              center = outerCenter,
              radius = outerRadius,
            ),
          radius = outerRadius,
          center = outerCenter,
        )
      }

      if (hasTint && animatedMidAlpha > 0.005f) {
        val midRadius = (maxDim * 0.48f) * animatedMidScale
        val midCenter = Offset(centerX, centerY + animatedMidOffsetY.toPx())
        drawCircle(
          brush =
            Brush.radialGradient(
              0.0f to animatedTint.copy(alpha = animatedMidAlpha),
              0.60f to animatedTint.copy(alpha = animatedMidAlpha * 0.35f),
              1.0f to Color.Transparent,
              center = midCenter,
              radius = midRadius,
            ),
          radius = midRadius,
          center = midCenter,
        )
      }
    }
    .graphicsLayer {
      shadowElevation = animatedElevation.toPx()
      this.shape = shape
      clip = false
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ambientShadowColor = animatedTint.copy(alpha = animatedContactAmbientAlpha)
        spotShadowColor =
          if (hasTint) animatedTint.copy(alpha = animatedContactSpotAlpha)
          else Color.Black.copy(alpha = animatedContactSpotAlpha)
      }
    }
}

/**
 * Barely-there 1dp top-to-bottom vertical specular highlight rim (10–14% white at the top edge
 * fading to 0–3% white at the bottom) that lends physical glass depth without harsh outlines.
 * Disabled automatically when [LocalIsPowerSaveMode] is active.
 */
@Composable
fun Modifier.rimLightBorder(
  shape: Shape,
  strokeWidth: Dp = 1.dp,
  topAlpha: Float = 0.13f,
  bottomAlpha: Float = 0.02f,
  powerSaveFallbackColor: Color? = null,
): Modifier {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  if (isPowerSaveMode) {
    return if (powerSaveFallbackColor != null) {
      this.border(strokeWidth, powerSaveFallbackColor, shape)
    } else {
      this
    }
  }
  val safeTop = topAlpha.coerceIn(0f, 0.14f)
  val safeBottom = bottomAlpha.coerceIn(0f, 0.03f)
  val midAlpha = (safeTop + safeBottom) * 0.35f
  val brush =
    remember(safeTop, midAlpha, safeBottom) {
      Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = safeTop),
        0.45f to Color.White.copy(alpha = midAlpha),
        1.0f to Color.White.copy(alpha = safeBottom),
      )
    }
  return this.border(width = strokeWidth, brush = brush, shape = shape)
}

/**
 * Subtle 120Hz spring press-down depth response (`0.97f` scale and optional compressed shadow).
 * Pass [interactionSource] when the caller already owns one, or leave null to passively observe
 * pointer events on [PointerEventPass.Initial] without consuming clicks or scroll drags.
 * Disabled when [LocalIsPowerSaveMode] is active; snaps to rest when [LocalIsAppInForeground] is
 * false.
 */
@Composable
fun Modifier.pressDepth(
  interactionSource: InteractionSource? = null,
  pressedScale: Float = 0.97f,
  restElevation: Dp = 0.dp,
  pressedElevation: Dp = 0.dp,
  shadowColor: Color = Color.Black,
  shape: Shape = RoundedCornerShape(12.dp),
): Modifier {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = LocalReducedMotion.current
  val isAppInForeground = LocalIsAppInForeground.current
  if (isPowerSaveMode || reducedMotion) return this

  val externalPressed =
    if (interactionSource != null) {
      interactionSource.collectIsPressedAsState().value
    } else {
      false
    }

  var pointerPressed by remember { mutableStateOf(false) }
  val effectivePressed = isAppInForeground && (externalPressed || pointerPressed)

  val springSpecFloat = MotionTokens.snappyFloat(reducedMotion = !isAppInForeground)
  val springSpecDp = MotionTokens.snappyDp(reducedMotion = !isAppInForeground)

  val scale by
    animateFloatAsState(
      targetValue = if (effectivePressed) pressedScale else 1f,
      animationSpec = springSpecFloat,
      label = "pressDepthScale",
    )
  val elevation by
    animateDpAsState(
      targetValue = if (effectivePressed) pressedElevation else restElevation,
      animationSpec = springSpecDp,
      label = "pressDepthElevation",
    )

  val observerModifier =
    if (interactionSource == null && isAppInForeground) {
      Modifier.pointerInput(Unit) {
        val touchSlopSq = viewConfiguration.touchSlop * viewConfiguration.touchSlop
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
          pointerPressed = true
          try {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              val change = event.changes.firstOrNull { it.id == down.id }
              if (change == null || !change.pressed || change.isConsumed) {
                break
              }
              val diff = change.position - down.position
              if (diff.getDistanceSquared() > touchSlopSq) {
                break
              }
            }
          } finally {
            pointerPressed = false
          }
        }
      }
    } else {
      Modifier
    }

  val hasShadow = restElevation > 0.dp || pressedElevation > 0.dp
  return this.then(observerModifier).graphicsLayer {
    scaleX = scale
    scaleY = scale
    if (hasShadow) {
      shadowElevation = elevation.toPx()
      this.shape = shape
      clip = false
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ambientShadowColor = shadowColor.copy(alpha = if (effectivePressed) 0.14f else 0.22f)
        spotShadowColor = shadowColor.copy(alpha = if (effectivePressed) 0.18f else 0.28f)
      }
    }
  }
}
