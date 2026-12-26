package echo.music.iad1tya.ui.theme

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {

  @Test
  fun springPhysicsMatchUnifiedLanguageSpec() {
    val snappy = MotionTokens.snappyFloat(reducedMotion = false) as SpringSpec<Float>
    assertEquals(0.85f, snappy.dampingRatio, 0.0001f)
    assertEquals(Spring.StiffnessMedium, snappy.stiffness, 0.0001f)

    val fluid = MotionTokens.fluidSheetFloat(reducedMotion = false) as SpringSpec<Float>
    assertEquals(0.82f, fluid.dampingRatio, 0.0001f)
    assertEquals(Spring.StiffnessMediumLow, fluid.stiffness, 0.0001f)

    val gentle = MotionTokens.gentleFloat(reducedMotion = false) as SpringSpec<Float>
    assertEquals(0.90f, gentle.dampingRatio, 0.0001f)
    assertEquals(Spring.StiffnessLow, gentle.stiffness, 0.0001f)
  }

  @Test
  fun reducedMotionReturnsSnapSpecs() {
    assertTrue(MotionTokens.snappyFloat(reducedMotion = true) is SnapSpec<*>)
    assertTrue(MotionTokens.snappyDp(reducedMotion = true) is SnapSpec<*>)
    assertTrue(MotionTokens.fluidSheetFloat(reducedMotion = true) is SnapSpec<*>)
    assertTrue(MotionTokens.fluidSheetDp(reducedMotion = true) is SnapSpec<*>)
    assertTrue(MotionTokens.gentleFloat(reducedMotion = true) is SnapSpec<*>)
    assertTrue(MotionTokens.gentleDp(reducedMotion = true) is SnapSpec<*>)
    assertTrue(MotionTokens.gentleColor(reducedMotion = true) is SnapSpec<*>)
  }

  @Test
  fun entranceStaggerDelayIsCapped() {
    assertEquals(0, MotionTokens.computeEntranceDelayMs(-2))
    assertEquals(0, MotionTokens.computeEntranceDelayMs(0))
    assertEquals(24, MotionTokens.computeEntranceDelayMs(1))
    assertEquals(120, MotionTokens.computeEntranceDelayMs(5))
    assertEquals(120, MotionTokens.computeEntranceDelayMs(42))
  }

  @Test
  fun headerParallaxIsSubtleAndDisabledUnderReducedMotion() {
    val rest =
      MotionTokens.computeHeaderParallax(
        firstVisibleItemIndex = 0,
        firstVisibleItemScrollOffsetPx = 0,
        baseOffsetYPx = -120f,
        maxCollapsePx = 400f,
        reducedMotion = false,
      )
    assertEquals(-120f, rest.translationYPx, 0.001f)
    assertEquals(1f, rest.scale, 0.001f)
    assertEquals(1f, rest.alpha, 0.001f)

    val collapsed =
      MotionTokens.computeHeaderParallax(
        firstVisibleItemIndex = 0,
        firstVisibleItemScrollOffsetPx = 400,
        baseOffsetYPx = -120f,
        maxCollapsePx = 400f,
        reducedMotion = false,
      )
    assertTrue(collapsed.translationYPx < rest.translationYPx)
    assertTrue(collapsed.scale in 0.95f..0.97f)
    assertTrue(collapsed.alpha in 0.35f..0.42f)

    val reduced =
      MotionTokens.computeHeaderParallax(
        firstVisibleItemIndex = 1,
        firstVisibleItemScrollOffsetPx = 300,
        baseOffsetYPx = -120f,
        maxCollapsePx = 400f,
        reducedMotion = true,
      )
    assertEquals(-120f, reduced.translationYPx, 0.001f)
    assertEquals(1f, reduced.scale, 0.001f)
    assertEquals(1f, reduced.alpha, 0.001f)
  }
}
