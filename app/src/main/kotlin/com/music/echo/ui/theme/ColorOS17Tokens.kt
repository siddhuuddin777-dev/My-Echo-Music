package echo.music.iad1tya.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode
import kotlin.math.abs

/**
 * Design tokens for ColorOS 17's Aquamorphic / Luminous Glass language tuned for pure `#000000`
 * 120Hz AMOLED displays.
 */
object ColorOS17Tokens {
  val AmoledBase = Color(0xFF000000)
  val LuminousAccent = Color(0xFF38BDF8)
  val LuminousAccentLight = Color(0xFF0284C7)

  // Translucent frosted glass layers over pure #000000
  const val GLASS_ALPHA_SUBTLE = 0.06f
  const val GLASS_ALPHA_CARD = 0.075f
  const val GLASS_ALPHA_ELEVATED = 0.10f

  // Specular 1dp top-to-bottom hairline border alphas
  const val HAIRLINE_TOP_ALPHA = 0.16f
  const val HAIRLINE_MID_ALPHA = 0.06f
  const val HAIRLINE_BOTTOM_ALPHA = 0.02f

  // Generous continuous Aquamorphic corner geometry
  val CardRadius: Dp = 24.dp
  val SheetRadius: Dp = 28.dp
  val PillRadius: Dp = 999.dp

  val CardShape: RoundedCornerShape = RoundedCornerShape(CardRadius)
  val SheetShape: RoundedCornerShape =
    RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius)
  val FloatingSheetShape: RoundedCornerShape = RoundedCornerShape(SheetRadius)
  val PillShape: RoundedCornerShape = RoundedCornerShape(PillRadius)

  val DragHandleWidth: Dp = 40.dp
  val DragHandleHeight: Dp = 4.dp

  /** Dark frosted glass base color. */
  val DarkSheetContainer = Color(0xFF101216).copy(alpha = 0.92f)
  val LightSheetContainer = Color(0xFFF6F8FB).copy(alpha = 0.95f)
}

/**
 * Clamps an extracted album-art RGB color down to low luminance so ambient backdrop glows and
 * tinted glass hairlines stay atmospheric and readable on pure `#000000` AMOLED.
 */
fun clampAmbientGlowRgb(rgb: Int, maxLuminance: Float = 0.34f): Int {
  var r = ((rgb shr 16) and 0xFF) / 255f
  var g = ((rgb shr 8) and 0xFF) / 255f
  var b = (rgb and 0xFF) / 255f

  val maxC = maxOf(r, g, b)
  val minC = minOf(r, g, b)
  val delta = maxC - minC

  var l = (maxC + minC) * 0.5f
  var s =
    if (delta == 0f) 0f
    else delta / (1f - abs(2f * l - 1f))
  val h =
    when {
      delta == 0f -> 0f
      maxC == r -> (((g - b) / delta) % 6f + 6f) % 6f
      maxC == g -> ((b - r) / delta) + 2f
      else -> ((r - g) / delta) + 4f
    }

  s = s.coerceIn(0f, 0.70f)
  l = l.coerceIn(0.10f, maxLuminance.coerceIn(0.12f, 0.45f))

  val c = (1f - abs(2f * l - 1f)) * s
  val x = c * (1f - abs((h % 2f) - 1f))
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

  val ri = ((nr + m).coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
  val gi = ((ng + m).coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
  val bi = ((nb + m).coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
  return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
}

/**
 * Applies a ColorOS 17 Luminous Glass frosted surface with a subtle `1dp` top-to-bottom specular
 * hairline border and optional clamped dynamic [accentTint].
 * Drops straight to flat `#000000` AMOLED (or soft light neutral) when Battery Saver is active.
 */
@Composable
fun Modifier.luminousGlassSurface(
  shape: Shape = ColorOS17Tokens.CardShape,
  glassAlpha: Float = ColorOS17Tokens.GLASS_ALPHA_CARD,
  accentTint: Color = Color.Transparent,
  borderTopAlpha: Float = ColorOS17Tokens.HAIRLINE_TOP_ALPHA,
  strokeWidth: Dp = 1.dp,
  clipContent: Boolean = true,
): Modifier {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val base = if (clipContent) this.clip(shape) else this

  if (isPowerSaveMode) {
    val flatFill = if (isLight) Color(0xFFF2F2F7) else ColorOS17Tokens.AmoledBase
    val flatEdge =
      if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f)
    return base.background(flatFill, shape).border(strokeWidth, flatEdge, shape)
  }

  val clampedFillAlpha = glassAlpha.coerceIn(0.04f, 0.12f)
  val hasTint = accentTint != Color.Transparent && accentTint.alpha > 0f
  val fillBrush =
    remember(isLight, clampedFillAlpha, accentTint, hasTint) {
      val topBase =
        if (isLight) Color.Black.copy(alpha = clampedFillAlpha * 0.65f)
        else Color.White.copy(alpha = clampedFillAlpha)
      val bottomBase =
        if (isLight) Color.Black.copy(alpha = clampedFillAlpha * 0.35f)
        else Color.White.copy(alpha = clampedFillAlpha * 0.65f)
      if (hasTint) {
        val tintTop = accentTint.copy(alpha = if (isLight) 0.08f else 0.11f)
        Brush.verticalGradient(
          listOf(
            androidx.compose.ui.graphics.lerp(topBase, tintTop, 0.45f),
            bottomBase,
          ),
        )
      } else {
        Brush.verticalGradient(listOf(topBase, bottomBase))
      }
    }

  val borderBrush =
    remember(isLight, borderTopAlpha, accentTint, hasTint) {
      val topColor =
        when {
          hasTint && !isLight ->
            androidx.compose.ui.graphics.lerp(
              Color.White.copy(alpha = borderTopAlpha),
              accentTint.copy(alpha = (borderTopAlpha + 0.06f).coerceAtMost(0.24f)),
              0.42f,
            )
          isLight -> Color.Black.copy(alpha = 0.10f)
          else -> Color.White.copy(alpha = borderTopAlpha)
        }
      val midColor =
        if (isLight) Color.Black.copy(alpha = 0.04f)
        else Color.White.copy(alpha = ColorOS17Tokens.HAIRLINE_MID_ALPHA)
      val bottomColor =
        if (isLight) Color.Black.copy(alpha = 0.02f)
        else Color.White.copy(alpha = ColorOS17Tokens.HAIRLINE_BOTTOM_ALPHA)
      Brush.verticalGradient(
        0.0f to topColor,
        0.45f to midColor,
        1.0f to bottomColor,
      )
    }

  return base.background(fillBrush, shape).border(strokeWidth, borderBrush, shape)
}
