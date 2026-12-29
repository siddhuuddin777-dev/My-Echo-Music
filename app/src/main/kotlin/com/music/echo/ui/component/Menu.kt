package echo.music.iad1tya.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import echo.music.iad1tya.ui.theme.MotionTokens
import echo.music.iad1tya.ui.theme.luminousGlassSurface

@Composable
fun Material3MenuGroup(items: List<Material3MenuItemData>, modifier: Modifier = Modifier) {
  if (items.isEmpty()) return
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val dividerColor =
    if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.07f)
  val hasCustomColors = items.any { it.cardColors != null }

  if (hasCustomColors) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      items.forEachIndexed { index, item ->
        val shape =
          when {
            items.size == 1 -> ColorOS17Tokens.CardShape
            index == 0 ->
              RoundedCornerShape(
                topStart = ColorOS17Tokens.CardRadius,
                topEnd = ColorOS17Tokens.CardRadius,
                bottomStart = 8.dp,
                bottomEnd = 8.dp,
              )
            index == items.size - 1 ->
              RoundedCornerShape(
                topStart = 8.dp,
                topEnd = 8.dp,
                bottomStart = ColorOS17Tokens.CardRadius,
                bottomEnd = ColorOS17Tokens.CardRadius,
              )
            else -> RoundedCornerShape(8.dp)
          }

        val rowModifier =
          Modifier.fillMaxWidth().animateContentSize().let { mod ->
            if (item.onClick != null) {
              mod
                .pressDepth(pressedScale = MotionTokens.PRESS_SCALE_CARD, shape = shape)
                .clickable(onClick = item.onClick)
            } else mod
          }

        if (item.cardColors != null) {
          Card(
            modifier = rowModifier,
            shape = shape,
            colors = item.cardColors,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          ) {
            if (item.customComposable != null) item.customComposable.invoke()
            else Material3MenuItemRow(item = item, isLight = isLight)
          }
        } else {
          Box(
            modifier =
              rowModifier.luminousGlassSurface(
                shape = shape,
                glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
              ),
          ) {
            if (item.customComposable != null) item.customComposable.invoke()
            else Material3MenuItemRow(item = item, isLight = isLight)
          }
        }
      }
    }
  } else {
    Column(
      modifier =
        modifier
          .fillMaxWidth()
          .luminousGlassSurface(
            shape = ColorOS17Tokens.CardShape,
            glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
          )
          .animateContentSize(),
    ) {
      items.forEachIndexed { index, item ->
        Box(
          modifier =
            Modifier.fillMaxWidth().let { mod ->
              if (item.onClick != null) {
                mod
                  .pressDepth(
                    pressedScale = MotionTokens.PRESS_SCALE_CARD,
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clickable(onClick = item.onClick)
              } else mod
            },
        ) {
          if (item.customComposable != null) {
            item.customComposable.invoke()
          } else {
            Material3MenuItemRow(item = item, isLight = isLight)
          }
        }
        if (index < items.lastIndex) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .padding(
                  start = if (item.icon != null) 66.dp else 18.dp,
                  end = 18.dp,
                )
                .height(0.5.dp)
                .background(dividerColor),
          )
        }
      }
    }
  }
}

@Composable
private fun Material3MenuItemRow(item: Material3MenuItemData, isLight: Boolean) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    item.icon?.let { icon ->
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
              if (isLight) Color.Black.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.08f),
            ),
        contentAlignment = Alignment.Center,
      ) {
        icon()
      }
      Spacer(modifier = Modifier.width(14.dp))
    }

    Column(modifier = Modifier.weight(1f)) {
      ProvideTextStyle(
        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
      ) {
        item.title?.invoke()
      }

      item.description?.let { desc ->
        Spacer(modifier = Modifier.height(2.dp))
        ProvideTextStyle(
          MaterialTheme.typography.bodySmall.copy(
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        ) {
          desc()
        }
      }
    }
    item.trailingContent?.let { trailing ->
      Spacer(modifier = Modifier.width(8.dp))
      trailing()
    }
  }
}

data class Material3MenuItemData(
  val icon: (@Composable () -> Unit)? = null,
  val title: (@Composable () -> Unit)? = null,
  val description: (@Composable () -> Unit)? = null,
  val onClick: (() -> Unit)? = null,
  val cardColors: CardColors? = null,
  val trailingContent: (@Composable () -> Unit)? = null,
  val customComposable: (@Composable () -> Unit)? = null,
)
