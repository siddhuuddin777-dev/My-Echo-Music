package echo.music.iad1tya.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
  val LuminousAccent = Color(0xFFFA2D48)
  val LuminousAccentLight = Color(0xFFE0243E)

  // Translucent glass token values (retained for geometry/test invariants)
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

  /** Solid opaque neutral sheet containers (no translucent blur haze). */
  val DarkSheetContainer = Color(0xFF141416)
  val LightSheetContainer = Color(0xFFF6F6F9)
}

/**
 * Clamps an extracted album-art RGB color down to low luminance so ambient backdrop glows and
 * tinted hairlines stay atmospheric and readable on pure `#000000` AMOLED.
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
 * Applies a crisp, opaque neutral surface matching ColorOS 17 rounded geometry with a subtle
 * hairline border (no frosted blur bleed). Drops straight to flat `#000000` AMOLED in Battery Saver.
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

  val fillColor =
    when {
      isPowerSaveMode -> if (isLight) Color(0xFFF2F2F7) else ColorOS17Tokens.AmoledBase
      isLight -> Color(0xFFF2F2F7)
      else -> Color(0xFF161618)
    }
  val borderColor =
    when {
      isLight -> Color.Black.copy(alpha = 0.08f)
      accentTint != Color.Transparent && accentTint.alpha > 0f && !isPowerSaveMode ->
        androidx.compose.ui.graphics.lerp(
          Color.White.copy(alpha = 0.09f),
          accentTint.copy(alpha = 0.16f),
          0.35f,
        )
      else -> Color.White.copy(alpha = 0.08f)
    }

  @Suppress("UNUSED_PARAMETER")
  val unusedAlpha = glassAlpha
  @Suppress("UNUSED_PARAMETER")
  val unusedTopAlpha = borderTopAlpha
  return base.background(fillColor, shape).border(strokeWidth, borderColor, shape)
}
