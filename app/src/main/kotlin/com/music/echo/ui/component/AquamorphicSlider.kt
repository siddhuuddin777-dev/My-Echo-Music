package echo.music.iad1tya.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.theme.MotionTokens
import echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode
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
 * Sleek ColorOS 17 Aquamorphic slim scrubber replacing the legacy Material3 default slider:
 * - Thin luminous track at rest (`3.5.dp`) with hidden thumb for minimal visual clutter.
 * - Softly thickens to `8.dp` on touch/drag via `MotionTokens.snappyDp` and reveals a subtle pill
 *   thumb with low-power glow halo (zero halo in Battery Saver).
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
  inactiveColor: Color = Color.White.copy(alpha = 0.18f),
  onDragStateChange: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val isPowerSaveMode = LocalIsPowerSaveMode.current
  val reducedMotion = LocalReducedMotion.current
  var isDragging by remember { mutableStateOf(false) }

  val currentRange by rememberUpdatedState(valueRange)
  val currentOnValueChange by rememberUpdatedState(onValueChange)
  val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
  val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)

  val fraction = computeScrubFraction(value, valueRange.start, valueRange.endInclusive)
  val trackHeight by
    animateDpAsState(
      targetValue = if (isDragging) 8.dp else 3.5.dp,
      animationSpec = MotionTokens.snappyDp(reducedMotion),
      label = "aquamorphicTrackHeight",
    )
  val thumbVisibility by
    animateFloatAsState(
      targetValue = if (isDragging) 1f else 0f,
      animationSpec = MotionTokens.snappyFloat(reducedMotion),
      label = "aquamorphicThumbVisibility",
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
    Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
      val cy = size.height * 0.5f
      val trackH = trackHeight.toPx()
      val radius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
      val activeWidth = (size.width * fraction).coerceIn(0f, size.width)

      // Inactive frosted track
      drawRoundRect(
        color = inactiveColor,
        topLeft = Offset(0f, cy - trackH * 0.5f),
        size = Size(size.width, trackH),
        cornerRadius = radius,
      )

      if (activeWidth > 0f) {
        // Subtle luminous ambient edge glow while dragging (skipped in Power Save Mode)
        if (!isPowerSaveMode && thumbVisibility > 0.02f) {
          val glowH = trackH * 2.2f
          drawRoundRect(
            brush =
              Brush.horizontalGradient(
                listOf(
                  accentGlowColor.copy(alpha = 0.08f * thumbVisibility),
                  accentGlowColor.copy(alpha = 0.28f * thumbVisibility),
                ),
                startX = 0f,
                endX = activeWidth,
              ),
            topLeft = Offset(0f, cy - glowH * 0.5f),
            size = Size(activeWidth, glowH),
            cornerRadius = CornerRadius(glowH * 0.5f, glowH * 0.5f),
          )
        }

        // Luminous active track
        val activeBrush =
          if (isPowerSaveMode) {
            Brush.horizontalGradient(listOf(activeColor, activeColor))
          } else {
            Brush.horizontalGradient(
              listOf(
                androidx.compose.ui.graphics.lerp(accentGlowColor, activeColor, 0.45f),
                activeColor,
              ),
              startX = 0f,
              endX = activeWidth.coerceAtLeast(1f),
            )
          }
        drawRoundRect(
          brush = activeBrush,
          topLeft = Offset(0f, cy - trackH * 0.5f),
          size = Size(activeWidth, trackH),
          cornerRadius = radius,
        )
      }

      // Minimal thumb hidden at rest, gracefully revealed on drag
      if (thumbVisibility > 0.02f) {
        val thumbRadius = (trackH * 0.85f).coerceAtLeast(5.5.dp.toPx()) * thumbVisibility
        val cx = activeWidth.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
        if (!isPowerSaveMode) {
          drawCircle(
            color = accentGlowColor.copy(alpha = 0.24f * thumbVisibility),
            radius = thumbRadius * 1.65f,
            center = Offset(cx, cy),
          )
        }
        drawCircle(
          color = Color.White.copy(alpha = thumbVisibility),
          radius = thumbRadius,
          center = Offset(cx, cy),
        )
      }
    }
  }
}
