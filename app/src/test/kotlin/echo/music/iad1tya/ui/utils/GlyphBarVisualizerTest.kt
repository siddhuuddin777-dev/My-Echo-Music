package echo.music.iad1tya.ui.utils

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphBarVisualizerTest {

  @Test
  fun silenceProducesZeroLevels() {
    val fft = ByteArray(128) { 0 }
    val levels = computeGlyphBandLevels(fft, bandCount = 6, maxLight = 4000)
    assertArrayEquals(IntArray(6) { 0 }, levels)
  }

  @Test
  fun loudSignalProducesPositiveBoundedLevels() {
    val fft = ByteArray(128)
    for (i in 2 until fft.size step 2) {
      fft[i] = 90
      fft[i + 1] = 40
    }
    val levels = computeGlyphBandLevels(fft, bandCount = 6, maxLight = 4000)
    assertEquals(6, levels.size)
    assertTrue(levels.all { it in 1..4000 })
  }

  @Test
  fun smoothingUsesFasterAttackThanRelease() {
    val rising = smoothGlyphLevels(IntArray(2) { 0 }, intArrayOf(4000, 2000), attack = 0.7f, release = 0.3f)
    val falling = smoothGlyphLevels(intArrayOf(4000, 2000), IntArray(2) { 0 }, attack = 0.7f, release = 0.3f)
    assertTrue(rising[0] > 4000 - falling[0])
    assertTrue(falling[0] in 1..3999)
  }

  @Test
  fun unavailableBackendNoOpsSafely() {
    var unavailableCalled = false
    val fake = object : GlyphHardwareBackend {
      override val isAvailable: Boolean = false
      override val bandCount: Int = 6
      override fun connect(onReady: () -> Unit, onDisconnected: () -> Unit) =
        error("Should never connect when unavailable")
      override fun renderLevels(levels: IntArray) = Unit
      override fun turnOffAndDisconnect() = Unit
    }
    val controller = GlyphBarVisualizerController(fake)
    controller.start(audioSessionId = 42, onUnavailable = { unavailableCalled = true })
    assertTrue(unavailableCalled)
    controller.stop()
  }
}
