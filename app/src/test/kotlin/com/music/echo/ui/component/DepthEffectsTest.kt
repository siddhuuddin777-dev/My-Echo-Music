package echo.music.iad1tya.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DepthEffectsTest {

  @Test
  fun powerSaveModeZeroesAllShadowLayers() {
    val playing =
      computeDynamicShadowMetrics(
        isPlaying = true,
        isMini = false,
        isDarkSurface = true,
        powerSaveMode = true,
      )
    val mini =
      computeDynamicShadowMetrics(
        isPlaying = true,
        isMini = true,
        isDarkSurface = false,
        powerSaveMode = true,
      )

    listOf(playing, mini).forEach { m ->
      assertEquals(0f, m.elevationDp, 0.0001f)
      assertEquals(0f, m.outerAlpha, 0.0001f)
      assertEquals(0f, m.midAlpha, 0.0001f)
      assertEquals(0f, m.contactAmbientAlpha, 0.0001f)
      assertEquals(0f, m.contactSpotAlpha, 0.0001f)
      assertEquals(1f, m.outerScale, 0.0001f)
    }
  }

  @Test
  fun playingShadowExpandsAndSoftensOverPaused() {
    val playing =
      computeDynamicShadowMetrics(
        isPlaying = true,
        isMini = false,
        isDarkSurface = true,
        powerSaveMode = false,
      )
    val paused =
      computeDynamicShadowMetrics(
        isPlaying = false,
        isMini = false,
        isDarkSurface = true,
        powerSaveMode = false,
      )

    assertTrue(playing.elevationDp > paused.elevationDp)
    assertTrue(playing.outerScale > paused.outerScale)
    assertTrue(playing.outerOffsetYDp > paused.outerOffsetYDp)
    assertTrue(playing.outerAlpha > paused.outerAlpha)
    assertTrue(playing.midAlpha > paused.midAlpha)
    assertTrue(playing.outerAlpha <= 0.30f)
    assertTrue(playing.contactSpotAlpha <= 0.36f)
  }

  @Test
  fun miniPlayerShadowRemainsSubtlerThanFullPlayer() {
    val full =
      computeDynamicShadowMetrics(
        isPlaying = true,
        isMini = false,
        isDarkSurface = true,
        powerSaveMode = false,
      )
    val mini =
      computeDynamicShadowMetrics(
        isPlaying = true,
        isMini = true,
        isDarkSurface = true,
        powerSaveMode = false,
      )

    assertTrue(mini.elevationDp < full.elevationDp)
    assertTrue(mini.outerScale < full.outerScale)
    assertTrue(mini.outerOffsetYDp < full.outerOffsetYDp)
  }

  @Test
  fun clampShadowTintRgbTamesPureWhiteAndPureBlack() {
    val whiteClamped = clampShadowTintRgb(0xFFFFFFFF.toInt())
    val blackClamped = clampShadowTintRgb(0xFF000000.toInt())

    val whiteR = (whiteClamped shr 16) and 0xFF
    val blackR = (blackClamped shr 16) and 0xFF
    assertTrue("Pure white should be darkened for velvety shadow, was $whiteR", whiteR in 120..160)
    assertTrue("Pure black should remain deep yet non-crushing, was $blackR", blackR in 45..80)
  }
}
