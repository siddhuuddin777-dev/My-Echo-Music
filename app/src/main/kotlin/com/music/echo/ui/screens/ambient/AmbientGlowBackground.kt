package echo.music.iad1tya.ui.screens.ambient

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.ui.theme.isNothingTheme
import echo.music.iad1tya.ui.theme.nothing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AmbientGlowBackground(mediaMetadata: MediaMetadata?, modifier: Modifier = Modifier) {
  val isNothing = MaterialTheme.isNothingTheme
  var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
  val context = LocalContext.current

  LaunchedEffect(mediaMetadata?.id, isNothing) {
    if (isNothing) return@LaunchedEffect
    val currentMetadata = mediaMetadata ?: return@LaunchedEffect
    val url = currentMetadata.thumbnailUrl ?: return@LaunchedEffect

    withContext(Dispatchers.IO) {
      val request =
        ImageRequest.Builder(context).data(url).size(100, 100).allowHardware(false).build()

      val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
      if (result != null) {
        val bitmap = result.image?.toBitmap()
        if (bitmap != null) {
          val fallbackColor = Color.DarkGray.toArgb()
          val palette =
            Palette.from(bitmap).maximumColorCount(8).resizeBitmapArea(100 * 100).generate()

          val extractedColors =
            listOfNotNull(
                palette.getVibrantColor(fallbackColor).let { Color(it) },
                palette.getLightVibrantColor(fallbackColor).let { Color(it) },
                palette.getDarkVibrantColor(fallbackColor).let { Color(it) },
                palette.getMutedColor(fallbackColor).let { Color(it) },
                palette.getLightMutedColor(fallbackColor).let { Color(it) },
                palette.getDarkMutedColor(fallbackColor).let { Color(it) },
              )
              .distinct()

          withContext(Dispatchers.Main) { gradientColors = extractedColors }
        }
      }
    }
  }

  if (isNothing) {
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.nothing.canvas))
    return
  }

  val isPowerSaveMode = echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode.current
  val isAppInForeground = echo.music.iad1tya.ui.utils.LocalIsAppInForeground.current
  if (isPowerSaveMode) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black))
    return
  }

  AnimatedContent(
    targetState = gradientColors,
    transitionSpec = { fadeIn(tween(1200)) togetherWith fadeOut(tween(1200)) },
    label = "GlowAnimatedContent",
    modifier = modifier,
  ) { colors ->
    if (colors.isNotEmpty()) {
      val progressState =
        if (isAppInForeground) {
          val infiniteTransition = rememberInfiniteTransition(label = "GlowAnimation")
          infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
              infiniteRepeatable(
                animation = tween(20000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
              ),
            label = "glowProgress",
          )
        } else {
          remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        }

      Box(
        modifier =
          Modifier.fillMaxSize().drawBehind {
            val progress = progressState.value
            val width = size.width
            val height = size.height

            fun rotatedColorAt(index: Int): Color {
              val n = colors.size
              val idx = index.toFloat() + progress * n
              val a = kotlin.math.floor(idx).toInt() % n
              val b = (a + 1) % n
              val frac = idx - kotlin.math.floor(idx)
              return androidx.compose.ui.graphics.lerp(
                colors.getOrElse(a) { Color.DarkGray },
                colors.getOrElse(b) { Color.DarkGray },
                frac,
              )
            }

            fun oscillate(min: Float, max: Float, phase: Float): Float {
              val v = kotlin.math.sin(2f * kotlin.math.PI.toFloat() * (progress + phase))
              return min + (max - min) * ((v + 1f) * 0.5f)
            }

            drawRect(color = Color(0xFF050505))
            val phases =
              floatArrayOf(0.00f, 0.20f, 0.33f, 0.44f, 0.55f, 0.66f)
            val alphas = floatArrayOf(0.85f, 0.80f, 0.75f, 0.70f, 0.65f, 0.60f)
            for (i in 0 until 6) {
              val c = rotatedColorAt(i)
              val ox = oscillate(if (i % 2 == 0) 0f else 1f, if (i % 2 == 0) 1f else 0f, phases[i])
              val oy = oscillate(0.1f * i, 1f - 0.1f * i, phases[i] + 0.07f)
              val r = width * oscillate(0.75f, 1.55f, phases[i] + 0.12f)
              drawRect(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(c.copy(alpha = alphas[i]), c.copy(alpha = alphas[i] * 0.5f), Color.Transparent),
                    center = Offset(width * ox, height * oy),
                    radius = r,
                  ),
              )
            }
          },
      )
    } else {
      Box(modifier = Modifier.fillMaxSize().background(Color.Black))
    }
  }
}
