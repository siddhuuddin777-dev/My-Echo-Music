package echo.music.iad1tya.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.utils.LocalReducedMotion

/**
 * Pure-Kotlin helper converting a value and range into a safe `[0f, 1f]` scrub fraction.
 */
fun computeScrubFraction(value: Float, start: Float, endInclusive: Float): Float {
  val span = endInclusive - start
  if (span <= 0f || value.isNaN()) return 0f
  return ((value - start) / span).coerceIn(0f, 1f)
}

/**
 * Minimal AMOLED flat horizontal progress bar:
 * - Thin flat white active track over muted gray inactive track.
 * - Minimal crisp vertical tick/line thumb that grows cleanly while dragging.
 * - Zero glow halos and crisp zero-overshoot 120Hz transitions.
 */
@Composable
fun AquamorphicSeekBar(
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
  enabled: Boolean = true,
  activeColor: Color = Color.White,
  accentGlowColor: Color = Color.White,
  inactiveColor: Color = Color.White.copy(alpha = 0.24f),
  onDragStateChange: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val reducedMotion = LocalReducedMotion.current
  var isDragging by remember { mutableStateOf(false) }

  val currentRange by rememberUpdatedState(valueRange)
  val currentOnValueChange by rememberUpdatedState(onValueChange)
  val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
  val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)

  val fraction = computeScrubFraction(value, valueRange.start, valueRange.endInclusive)
  val animSpecDp =
    if (reducedMotion) snap<androidx.compose.ui.unit.Dp>()
    else tween<androidx.compose.ui.unit.Dp>(durationMillis = 120, easing = FastOutSlowInEasing)
  val trackHeight by
    animateDpAsState(
      targetValue = if (isDragging) 4.5.dp else 3.dp,
      animationSpec = animSpecDp,
      label = "minimalSeekTrackHeight",
    )
  val thumbHeight by
    animateDpAsState(
      targetValue = if (isDragging) 16.dp else 12.dp,
      animationSpec = animSpecDp,
      label = "minimalSeekThumbHeight",
    )
  val thumbWidth by
    animateDpAsState(
      targetValue = if (isDragging) 3.5.dp else 2.5.dp,
      animationSpec = animSpecDp,
      label = "minimalSeekThumbWidth",
    )

  fun emitAtX(x: Float, width: Float) {
    if (width <= 0f) return
    val f = (x / width).coerceIn(0f, 1f)
    val range = currentRange
    val nextVal = range.start + (range.endInclusive - range.start) * f
    currentOnValueChange(nextVal)
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .fillMaxWidth()
        .height(28.dp)
        .then(
          if (enabled) {
            Modifier.pointerInput(Unit) {
                detectTapGestures(
                  onPress = { offset ->
                    isDragging = true
                    currentOnDragStateChange(true)
                    emitAtX(offset.x, size.width.toFloat())
                    val released = tryAwaitRelease()
                    if (released) {
                      isDragging = false
                      currentOnDragStateChange(false)
                      currentOnFinished()
                    }
                  },
                )
              }
              .pointerInput(Unit) {
                detectHorizontalDragGestures(
                  onDragStart = { offset ->
                    isDragging = true
                    currentOnDragStateChange(true)
                    emitAtX(offset.x, size.width.toFloat())
                  },
                  onDragCancel = {
                    isDragging = false
                    currentOnDragStateChange(false)
                    currentOnFinished()
                  },
                  onDragEnd = {
                    isDragging = false
                    currentOnDragStateChange(false)
                    currentOnFinished()
                  },
                  onHorizontalDrag = { change, _ ->
                    change.consume()
                    emitAtX(change.position.x, size.width.toFloat())
                  },
                )
              }
          } else {
            Modifier
          },
        ),
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
      val cy = size.height * 0.5f
      val trackH = trackHeight.toPx()
      val radius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
      val activeWidth = (size.width * fraction).coerceIn(0f, size.width)

      // Muted flat inactive track
      drawRoundRect(
        color = inactiveColor,
        topLeft = Offset(0f, cy - trackH * 0.5f),
        size = Size(size.width, trackH),
        cornerRadius = radius,
      )

      // Clean solid active track
      if (activeWidth > 0f) {
        drawRoundRect(
          color = activeColor,
          topLeft = Offset(0f, cy - trackH * 0.5f),
          size = Size(activeWidth, trackH),
          cornerRadius = radius,
        )
      }

      // Minimal vertical tick/line thumb
      val tW = thumbWidth.toPx()
      val tH = thumbHeight.toPx()
      val tx = (activeWidth - tW * 0.5f).coerceIn(0f, (size.width - tW).coerceAtLeast(0f))
      drawRoundRect(
        color = activeColor,
        topLeft = Offset(tx, cy - tH * 0.5f),
        size = Size(tW, tH),
        cornerRadius = CornerRadius(tW * 0.5f, tW * 0.5f),
      )
    }
  }
}
