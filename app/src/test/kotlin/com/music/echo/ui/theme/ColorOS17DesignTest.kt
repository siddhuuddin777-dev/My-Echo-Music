package echo.music.iad1tya.ui.theme

import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.component.computeScrubFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorOS17DesignTest {

  @Test
  fun aquamorphicGeometryMatchesSpec() {
    assertEquals(24.dp, ColorOS17Tokens.CardRadius)
    assertEquals(28.dp, ColorOS17Tokens.SheetRadius)
    assertEquals(999.dp, ColorOS17Tokens.PillRadius)
    assertTrue(ColorOS17Tokens.GLASS_ALPHA_SUBTLE in 0.05f..0.07f)
    assertTrue(ColorOS17Tokens.GLASS_ALPHA_CARD in 0.06f..0.09f)
    assertTrue(ColorOS17Tokens.GLASS_ALPHA_ELEVATED in 0.09f..0.11f)
  }

  @Test
  fun clampAmbientGlowRgbCapsBrightnessForAmoled() {
    val brightWhite = clampAmbientGlowRgb(0xFFFFFFFF.toInt(), maxLuminance = 0.34f)
    val brightRed = clampAmbientGlowRgb(0xFFFF4040.toInt(), maxLuminance = 0.34f)

    val whiteMax = maxOf((brightWhite shr 16) and 0xFF, (brightWhite shr 8) and 0xFF, brightWhite and 0xFF)
    assertTrue("Clamped white max channel should stay dark (<= 95), was $whiteMax", whiteMax <= 95)
    val redR = (brightRed shr 16) and 0xFF
    val redG = (brightRed shr 8) and 0xFF
    assertTrue("Hue should remain red-dominant ($redR vs $redG)", redR > redG)
  }

  @Test
  fun computeScrubFractionClampsSafely() {
    assertEquals(0f, computeScrubFraction(50f, 0f, 0f), 0.0001f)
    assertEquals(0f, computeScrubFraction(-20f, 0f, 100f), 0.0001f)
    assertEquals(0.5f, computeScrubFraction(50f, 0f, 100f), 0.0001f)
    assertEquals(1f, computeScrubFraction(150f, 0f, 100f), 0.0001f)
    assertEquals(0f, computeScrubFraction(Float.NaN, 0f, 100f), 0.0001f)
  }
}
