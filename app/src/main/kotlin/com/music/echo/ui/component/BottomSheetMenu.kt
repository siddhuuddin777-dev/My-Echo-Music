package echo.music.iad1tya.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.theme.cyberpunk
import echo.music.iad1tya.ui.theme.isCyberpunkTheme
import echo.music.iad1tya.ui.theme.isNothingTheme
import echo.music.iad1tya.ui.theme.nothing

val LocalMenuState = compositionLocalOf { MenuState() }

@Stable
class MenuState(
  isVisible: Boolean = false,
  content: @Composable ColumnScope.() -> Unit = {},
) {
  var isVisible by mutableStateOf(isVisible)
  var content by mutableStateOf(content)

  fun show(content: @Composable ColumnScope.() -> Unit) {
    isVisible = true
    this.content = content
  }

  fun dismiss() {
    isVisible = false
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedBottomSheet(
  isVisible: Boolean,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
  sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
  shape: Shape = BottomSheetDefaults.ExpandedShape,
  containerColor: Color = BottomSheetDefaults.ContainerColor,
  contentColor: Color = contentColorFor(containerColor),
  tonalElevation: Dp = 0.dp,
  scrimColor: Color = BottomSheetDefaults.ScrimColor,
  dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
  contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
  properties: ModalBottomSheetProperties = ModalBottomSheetDefaults.properties,
  content: @Composable ColumnScope.() -> Unit,
) {
  var lastContent by remember { mutableStateOf(content) }

  LaunchedEffect(content) {
    if (isVisible) {
      lastContent = content
    }
  }

  LaunchedEffect(isVisible) {
    if (isVisible) {
      sheetState.show()
    } else {
      sheetState.hide()
    }
  }

  if (!sheetState.isVisible && !isVisible) {
    return
  }

  val reducedMotion = echo.music.iad1tya.ui.utils.LocalReducedMotion.current
  val sheetScale by
    androidx.compose.animation.core.animateFloatAsState(
      targetValue = if (isVisible) 1f else 0.96f,
      animationSpec = echo.music.iad1tya.ui.theme.MotionTokens.fluidSheetFloat(reducedMotion),
      label = "animatedSheetScale",
    )
  val sheetAlpha by
    androidx.compose.animation.core.animateFloatAsState(
      targetValue = if (isVisible) 1f else 0f,
      animationSpec =
        androidx.compose.animation.core.tween(
          durationMillis =
            if (reducedMotion) echo.music.iad1tya.ui.theme.MotionTokens.REDUCED_FADE_MS else 180,
        ),
      label = "animatedSheetAlpha",
    )

  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    sheetState = sheetState,
    sheetMaxWidth = sheetMaxWidth,
    shape = shape,
    containerColor = containerColor,
    contentColor = contentColor,
    tonalElevation = tonalElevation,
    scrimColor = scrimColor,
    dragHandle = dragHandle,
    contentWindowInsets = contentWindowInsets,
    properties = properties,
    content = {
      Column(
        modifier =
          Modifier.fillMaxWidth().graphicsLayer {
            scaleX = sheetScale
            scaleY = sheetScale
            alpha = sheetAlpha
          },
        content = lastContent,
      )
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetMenu(
  modifier: Modifier = Modifier,
  state: MenuState,
  background: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
  val focusManager = LocalFocusManager.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val isCyberpunk = MaterialTheme.isCyberpunkTheme
  val cyber = MaterialTheme.cyberpunk
  val isPowerSaveMode = echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode.current
  val isLightSheet = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val resolvedBackground =
    when {
      isCyberpunk -> cyber.surface1
      isNothing -> tokens.surface1
      isPowerSaveMode ->
        if (isLightSheet) Color(0xFFF2F2F7) else echo.music.iad1tya.ui.theme.ColorOS17Tokens.AmoledBase
      isLightSheet -> echo.music.iad1tya.ui.theme.ColorOS17Tokens.LightSheetContainer
      else -> echo.music.iad1tya.ui.theme.ColorOS17Tokens.DarkSheetContainer
    }
  val sheetShape =
    when {
      isCyberpunk -> CutCornerShape(topStart = 18.dp, topEnd = 18.dp)
      isNothing -> RoundedCornerShape(topStart = tokens.sheetRadius, topEnd = tokens.sheetRadius)
      else -> echo.music.iad1tya.ui.theme.ColorOS17Tokens.SheetShape
    }

  AnimatedBottomSheet(
    isVisible = state.isVisible,
    onDismissRequest = {
      focusManager.clearFocus()
      state.isVisible = false
    },
    sheetState = sheetState,
    shape = sheetShape,
    containerColor = resolvedBackground,
    contentColor =
      when {
        isCyberpunk -> cyber.textPrimary
        isNothing -> tokens.textPrimary
        else -> MaterialTheme.colorScheme.onSurface
      },
    dragHandle = {
      Box(
        modifier =
          Modifier.padding(vertical = 12.dp)
            .size(
              width = echo.music.iad1tya.ui.theme.ColorOS17Tokens.DragHandleWidth,
              height = echo.music.iad1tya.ui.theme.ColorOS17Tokens.DragHandleHeight,
            )
            .clip(echo.music.iad1tya.ui.theme.ColorOS17Tokens.PillShape)
            .background(
              when {
                isCyberpunk -> cyber.accentCyan.copy(alpha = 0.7f)
                isNothing -> tokens.textMuted
                isLightSheet -> Color.Black.copy(alpha = 0.18f)
                else -> Color.White.copy(alpha = 0.24f)
              },
            ),
      )
    },
    modifier =
      modifier.fillMaxHeight().then(
        if (!isNothing && !isCyberpunk) {
          Modifier.rimLightBorder(
            shape = sheetShape,
            topAlpha = 0.14f,
            bottomAlpha = 0.01f,
          )
        } else Modifier,
      ),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { state.content(this) }
  }
}
