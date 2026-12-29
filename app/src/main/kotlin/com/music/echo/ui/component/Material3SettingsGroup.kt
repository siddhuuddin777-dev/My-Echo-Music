package echo.music.iad1tya.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import echo.music.iad1tya.ui.theme.MotionTokens
import echo.music.iad1tya.ui.theme.aiGlowBorder
import echo.music.iad1tya.ui.theme.cyberpunk
import echo.music.iad1tya.ui.theme.isCyberpunkTheme
import echo.music.iad1tya.ui.theme.isNothingTheme
import echo.music.iad1tya.ui.theme.luminousGlassSurface
import echo.music.iad1tya.ui.theme.nothing
import echo.music.iad1tya.ui.utils.scrollToOnHighlight

@Composable
fun Material3SettingsGroup(
  title: String? = null,
  compact: Boolean = false,
  scrollState: ScrollState? = null,
  isAiGroup: Boolean = false,
  items: List<Material3SettingsItem>,
) {
  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val isCyberpunk = MaterialTheme.isCyberpunkTheme
  val cyber = MaterialTheme.cyberpunk
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  Column(modifier = Modifier.fillMaxWidth()) {
    title?.let {
      if (isCyberpunk) {
        CyberpunkSectionHeader(
          title = it,
          modifier =
            Modifier.padding(
              bottom = if (compact) 6.dp else 10.dp,
              top = if (compact) 4.dp else 8.dp,
              start = 4.dp,
              end = 4.dp,
            ),
        )
      } else if (isNothing) {
        NothingSectionHeader(
          title = it,
          modifier =
            Modifier.padding(
              bottom = if (compact) 6.dp else 10.dp,
              top = if (compact) 4.dp else 8.dp,
              start = 4.dp,
              end = 4.dp,
            ),
        )
      } else {
        Text(
          text = it.uppercase(),
          style =
            MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 0.8.sp,
              fontSize = 11.5.sp,
            ),
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          modifier =
            Modifier.padding(
              bottom = if (compact) 6.dp else 8.dp,
              top = if (compact) 4.dp else 8.dp,
              start = 12.dp,
            ),
        )
      }
    }

    if (isCyberpunk) {
      Card(
        modifier = Modifier.fillMaxWidth().cyberpunkNeonBorder(cyber.cardShape).animateContentSize(),
        shape = cyber.cardShape,
        colors = CardDefaults.cardColors(containerColor = cyber.surface1),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          items.forEachIndexed { index, item ->
            Material3SettingsItemRow(item = item, compact = compact, scrollState = scrollState)
            if (index < items.lastIndex) {
              CyberpunkDivider(color = cyber.border, modifier = Modifier.padding(horizontal = 16.dp))
            }
          }
        }
      }
    } else if (isNothing) {
      Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.surface1),
        border = BorderStroke(tokens.borderWidth, tokens.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          items.forEachIndexed { index, item ->
            Material3SettingsItemRow(item = item, compact = compact, scrollState = scrollState)
            if (index < items.lastIndex) {
              NothingDottedDivider(
                color = tokens.border,
                modifier = Modifier.padding(horizontal = if (compact) 14.dp else 20.dp),
              )
            }
          }
        }
      }
    } else {
      val groupShape = ColorOS17Tokens.CardShape
      val dividerColor =
        if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.07f)
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .luminousGlassSurface(
              shape = groupShape,
              glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
            )
            .then(
              if (isAiGroup) {
                Modifier.aiGlowBorder(
                  shape = groupShape,
                  active = true,
                  strokeWidth = 1.dp,
                  glowAlpha = 0.16f,
                )
              } else Modifier,
            )
            .animateContentSize(),
      ) {
        items.forEachIndexed { index, item ->
          Material3SettingsItemRow(
            item = item,
            compact = compact,
            scrollState = scrollState,
            useGlassBadges = true,
          )
          if (index < items.lastIndex) {
            val hasLeadingIcon = item.icon != null || item.customIcon != null
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(
                    start = if (!hasLeadingIcon) 18.dp else if (compact) 62.dp else 68.dp,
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
}

@Composable
private fun Material3SettingsItemRow(
  item: Material3SettingsItem,
  compact: Boolean = false,
  scrollState: ScrollState? = null,
  useGlassBadges: Boolean = false,
) {
  val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val clickableEnabled = item.enabled && item.onClick != null
  val highlightBg =
    if (useGlassBadges && item.isHighlighted) {
      MaterialTheme.colorScheme.primary.copy(alpha = if (isLight) 0.10f else 0.14f)
    } else Color.Transparent

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(highlightBg)
        .then(
          if (useGlassBadges && clickableEnabled) {
            Modifier.pressDepth(
              pressedScale = MotionTokens.PRESS_SCALE_CARD,
              shape = RoundedCornerShape(14.dp),
            )
          } else Modifier,
        )
        .clickable(
          enabled = clickableEnabled,
          onClick = { item.onClick?.invoke() },
        )
        .then(
          if (scrollState != null) Modifier.scrollToOnHighlight(scrollState, item.isHighlighted)
          else Modifier,
        )
        .padding(
          horizontal = if (compact) 14.dp else 18.dp,
          vertical = if (compact) 10.dp else 14.dp,
        ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val badgeSize = if (compact) 34.dp else 36.dp
    val badgeShape = item.iconShape ?: RoundedCornerShape(11.dp)
    val badgeBg =
      when {
        !useGlassBadges || !item.tintIcon -> Color.Transparent
        item.isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        isLight -> Color.Black.copy(alpha = 0.055f)
        else -> Color.White.copy(alpha = 0.08f)
      }

    if (item.customIcon != null) {
      Box(
        modifier =
          Modifier.size(badgeSize)
            .clip(badgeShape)
            .background(
              if (useGlassBadges) {
                if (isLight) Color.Black.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.08f)
              } else Color.Transparent,
            ),
        contentAlignment = Alignment.Center,
      ) {
        item.customIcon.invoke()
      }
      Spacer(modifier = Modifier.width(if (compact) 14.dp else 14.dp))
    } else
      item.icon?.let { icon ->
        Box(
          modifier = Modifier.size(badgeSize).clip(badgeShape).background(badgeBg),
          contentAlignment = Alignment.Center,
        ) {
          if (item.showBadge) {
            BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.error) }) {
              if (item.tintIcon) {
                Icon(
                  painter = icon,
                  contentDescription = null,
                  tint =
                    if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    else if (item.isHighlighted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                  modifier = Modifier.size(if (compact) 19.dp else 20.dp),
                )
              } else {
                Image(
                  painter = icon,
                  contentDescription = null,
                  modifier = Modifier.size(badgeSize),
                  contentScale = ContentScale.Crop,
                )
              }
            }
          } else {
            if (item.tintIcon) {
              Icon(
                painter = icon,
                contentDescription = null,
                tint =
                  if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                  else if (item.isHighlighted) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                modifier = Modifier.size(if (compact) 19.dp else 20.dp),
              )
            } else {
              Image(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(badgeSize),
                contentScale = ContentScale.Crop,
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(if (compact) 12.dp else 14.dp))
      }

    Column(modifier = Modifier.weight(1f)) {
      ProvideTextStyle(
        MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Medium,
          color =
            if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            else MaterialTheme.colorScheme.onSurface,
        ),
      ) {
        item.title()
      }

      item.description?.let { desc ->
        Spacer(modifier = Modifier.height(2.dp))
        ProvideTextStyle(
          MaterialTheme.typography.bodySmall.copy(
            fontSize = 13.sp,
            color =
              if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              else MaterialTheme.colorScheme.onSurfaceVariant,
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

data class Material3SettingsItem(
  val icon: Painter? = null,
  val customIcon: (@Composable () -> Unit)? = null,
  val title: @Composable () -> Unit,
  val description: (@Composable () -> Unit)? = null,
  val trailingContent: (@Composable () -> Unit)? = null,
  val showBadge: Boolean = false,
  val isHighlighted: Boolean = false,
  val tintIcon: Boolean = true,
  val iconShape: Shape? = null,
  val enabled: Boolean = true,
  val onClick: (() -> Unit)? = null,
)
