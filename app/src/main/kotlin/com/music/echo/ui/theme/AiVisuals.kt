package echo.music.iad1tya.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.R
import echo.music.iad1tya.ui.utils.LocalIsAppInForeground
import echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode
import echo.music.iad1tya.ui.utils.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated iridescent visual identity exclusively for active AI surfaces on pure `#000000` AMOLED.
 * Automatically pauses or collapses to static minimal hairlines under Battery Saver, Android
 * "Remove animations", or when the app is backgrounded / screen is off.
 */
object AiVisualTokens {
  val Violet = Color(0xFF8B5CF6)
  val ElectricCyan = Color(0xFF22D3EE)
  val SoftIndigo = Color(0xFF6366F1)
  val Magenta = Color(0xFFE879F9)

  val AuroraStops: List<Color> = listOf(Violet, ElectricCyan, SoftIndigo, Magenta, Violet)

  const val AURORA_CYCLE_MS = 4800
  const val SHIMMER_CYCLE_MS = 1600
  const val PULSE_CYCLE_MS = 2200
}

/**
 * Pure-Kotlin phase-shifted gradient offset calculation so tests can verify bounds deterministically
 * without Compose runtime overhead.
 */
fun computeAuroraEndpoints(phase: Float, width: Float, height: Float): Pair<Offset, Offset> {
  val normalized = ((phase % 1f) + 1f) % 1f
  val angle = normalized * (2f * PI.toFloat())
  val cx = width * 0.5f
  val cy = height * 0.5f
  val rx = width.coerceAtLeast(1f) * 0.72f
  val ry = height.coerceAtLeast(1f) * 0.72f
  val dx = cos(angle) * rx
  val dy = sin(angle) * ry
  return Offset(cx - dx, cy - dy) to Offset(cx + dx, cy + dy)
}

/** Returns a smooth cycling `[0f, 1f)` aurora phase, or static `0f` when animations must pause. */
@Composable
fun rememberAiAuroraPhase(
  active: Boolean = true,
  durationMs: Int = AiVisualTokens.AURORA_CYCLE_MS,
): State<Float> {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = LocalReducedMotion.current
  val isForeground = LocalIsAppInForeground.current
  val shouldAnimate = active && isForeground && !isPowerSaveMode && !reducedMotion

  if (!shouldAnimate) {
    return remember { mutableFloatStateOf(0f) }
  }
  val transition = rememberInfiniteTransition(label = "aiAuroraTransition")
  return transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(durationMillis = durationMs, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
    label = "aiAuroraPhase",
  )
}

/** Builds a shifting multi-stop violet → cyan → indigo → magenta gradient brush. */
fun aiAuroraBrush(
  phase: Float,
  width: Float = 420f,
  height: Float = 120f,
  alpha: Float = 1f,
): Brush {
  val (start, end) = computeAuroraEndpoints(phase, width, height)
  val colors =
    if (alpha >= 0.999f) AiVisualTokens.AuroraStops
    else AiVisualTokens.AuroraStops.map { it.copy(alpha = alpha.coerceIn(0f, 1f)) }
  return Brush.linearGradient(colors = colors, start = start, end = end)
}

/**
 * Reusable iridescent AI border + soft outer glow halo drawn in `drawWithCache` so it never
 * triggers relayouts. Drops cleanly to a static low-alpha border in Battery Saver / reduced motion.
 */
@Composable
fun Modifier.aiGlowBorder(
  shape: Shape = ColorOS17Tokens.CardShape,
  active: Boolean = true,
  strokeWidth: Dp = 1.25.dp,
  glowAlpha: Float = 0.24f,
  borderAlpha: Float = 0.85f,
): Modifier {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = LocalReducedMotion.current
  val phaseState = rememberAiAuroraPhase(active = active)

  if (!active) {
    return this.border(
      width = 1.dp,
      color = Color.White.copy(alpha = 0.10f),
      shape = shape,
    )
  }

  if (isPowerSaveMode || reducedMotion) {
    val staticBrush =
      remember(borderAlpha) {
        aiAuroraBrush(phase = 0.15f, alpha = (borderAlpha * 0.65f).coerceIn(0.2f, 0.7f))
      }
    return this.border(width = strokeWidth, brush = staticBrush, shape = shape)
  }

  return this.drawWithCache {
    val strokePx = strokeWidth.toPx()
    val glowStrokePx = strokePx * 4.5f
    val outline = shape.createOutline(size, layoutDirection, this)
    val path =
      when (outline) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
      }

    onDrawWithContent {
      drawContent()
      val phase = phaseState.value
      if (glowAlpha > 0f) {
        val glowBrush =
          aiAuroraBrush(
            phase = phase,
            width = size.width,
            height = size.height,
            alpha = glowAlpha.coerceIn(0f, 0.45f),
          )
        when (outline) {
          is Outline.Rounded ->
            drawRoundRect(
              brush = glowBrush,
              cornerRadius =
                CornerRadius(
                  x = outline.roundRect.topLeftCornerRadius.x,
                  y = outline.roundRect.topLeftCornerRadius.y,
                ),
              style = Stroke(width = glowStrokePx),
            )
          else -> drawPath(path = path, brush = glowBrush, style = Stroke(width = glowStrokePx))
        }
      }
      val crispBrush =
        aiAuroraBrush(
          phase = phase,
          width = size.width,
          height = size.height,
          alpha = borderAlpha.coerceIn(0.2f, 1f),
        )
      drawPath(path = path, brush = crispBrush, style = Stroke(width = strokePx))
    }
  }
}

/** Smooth aurora shimmer sweep for AI loading placeholders (static tint when Battery Saver is on). */
@Composable
fun Modifier.aiShimmer(
  shape: Shape = ColorOS17Tokens.CardShape,
  active: Boolean = true,
): Modifier {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = LocalReducedMotion.current
  val isForeground = LocalIsAppInForeground.current
  val shouldAnimate = active && isForeground && !isPowerSaveMode && !reducedMotion

  val base = this.clip(shape)
  if (!shouldAnimate) {
    return base.background(AiVisualTokens.SoftIndigo.copy(alpha = 0.08f), shape)
  }

  val phaseState =
    rememberAiAuroraPhase(active = true, durationMs = AiVisualTokens.SHIMMER_CYCLE_MS)

  return base.drawWithCache {
    onDrawBehind {
      val sweepX = (phaseState.value * 2f - 0.5f) * size.width
      val brush =
        Brush.linearGradient(
          colors =
            listOf(
              AiVisualTokens.Violet.copy(alpha = 0.06f),
              AiVisualTokens.ElectricCyan.copy(alpha = 0.16f),
              AiVisualTokens.Magenta.copy(alpha = 0.10f),
              AiVisualTokens.Violet.copy(alpha = 0.06f),
            ),
          start = Offset(sweepX, 0f),
          end = Offset(sweepX + size.width * 0.65f, size.height),
        )
      drawRect(brush = brush)
    }
  }
}

/** Soft breathing sparkle icon tinted with [AiVisualTokens.AuroraStops]. */
@Composable
fun AiSparkleIcon(
  modifier: Modifier = Modifier,
  active: Boolean = true,
  thinking: Boolean = false,
  contentDescription: String? = null,
  imageVector: ImageVector? = null,
) {
  val phaseState =
    rememberAiAuroraPhase(
      active = active,
      durationMs = if (thinking) AiVisualTokens.PULSE_CYCLE_MS else AiVisualTokens.AURORA_CYCLE_MS,
    )
  val pulseScale =
    if (thinking) 0.94f + 0.12f * ((sin(phaseState.value * 2f * PI.toFloat()) + 1f) * 0.5f)
    else 1f
  val iconModifier =
    modifier.graphicsLayer {
      scaleX = pulseScale
      scaleY = pulseScale
      alpha = if (active) 1f else 0.72f
    }

  if (imageVector != null) {
    Icon(
      imageVector = imageVector,
      contentDescription = contentDescription,
      tint =
        if (active) AiVisualTokens.ElectricCyan else Color.White.copy(alpha = 0.65f),
      modifier = iconModifier,
    )
  } else {
    Icon(
      painter = painterResource(R.drawable.sparks),
      contentDescription = contentDescription,
      tint =
        if (active) {
          androidx.compose.ui.graphics.lerp(
            AiVisualTokens.Violet,
            AiVisualTokens.ElectricCyan,
            ((sin(phaseState.value * 2f * PI.toFloat()) + 1f) * 0.5f),
          )
        } else {
          Color.White.copy(alpha = 0.65f)
        },
      modifier = iconModifier,
    )
  }
}

/** Shared transition for AI result arrival (smooth fade + gentle scale settle). */
fun aiContentTransition(reducedMotion: Boolean = false): ContentTransform =
  if (reducedMotion) {
    fadeIn(tween(MotionTokens.REDUCED_FADE_MS)) togetherWith
      fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
  } else {
    (fadeIn(tween(240)) +
      scaleIn(
        initialScale = 0.97f,
        animationSpec =
          spring(
            dampingRatio = MotionTokens.SNAPPY_DAMPING,
            stiffness = MotionTokens.SNAPPY_STIFFNESS,
          ),
      )) togetherWith
      (fadeOut(tween(140)) +
        scaleOut(
          targetScale = 0.98f,
          animationSpec =
            spring(
              dampingRatio = MotionTokens.SNAPPY_DAMPING,
              stiffness = MotionTokens.SNAPPY_STIFFNESS,
            ),
        ))
  }

@Composable
fun <S> AiTransitionContent(
  targetState: S,
  modifier: Modifier = Modifier,
  content: @Composable (targetState: S) -> Unit,
) {
  val reducedMotion = LocalReducedMotion.current
  AnimatedContent(
    targetState = targetState,
    transitionSpec = { aiContentTransition(reducedMotion) },
    modifier = modifier,
    label = "aiContentTransition",
  ) { state ->
    content(state)
  }
}
