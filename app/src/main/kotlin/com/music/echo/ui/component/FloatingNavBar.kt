/** vivimusic Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
@file:OptIn(ExperimentalSharedTransitionApi::class)

package echo.music.iad1tya.ui.component

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.ui.component.floatingtabbar.FloatingTabBar
import echo.music.iad1tya.ui.component.floatingtabbar.FloatingTabBarDefaults
import echo.music.iad1tya.ui.component.floatingtabbar.FloatingTabBarScrollConnection
import echo.music.iad1tya.ui.player.FloatingMiniPlayer
import echo.music.iad1tya.ui.screens.Screens
import echo.music.iad1tya.ui.theme.ColorOS17Tokens
import echo.music.iad1tya.ui.theme.NothingRed
import echo.music.iad1tya.ui.theme.clampAmbientGlowRgb
import echo.music.iad1tya.ui.theme.cyberpunk
import echo.music.iad1tya.ui.theme.isCyberpunkTheme
import echo.music.iad1tya.ui.theme.isNothingTheme
import echo.music.iad1tya.ui.theme.luminousGlassSurface
import echo.music.iad1tya.ui.theme.nothing
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import echo.music.iad1tya.LocalPlayerConnection

/**
 * The iOS 26 style floating navigation bar, an alternative to [AppNavigationBar].
 *
 * Collapses to an inline pill while scrolling down (driven by [scrollConnection]) and expands back
 * on scroll up. The search destination is rendered as the standalone circular tab. When the liquid
 * glass effect is enabled for the navigation bar, the tab bar and MiniPlayer render as frosted
 * liquid glass surfaces.
 *
 * When [showPlayerAccessory] is true the now playing controls dock into the bar as a floating
 * squircle pill above the tabs when expanded (or inline when collapsed) and [onAccessoryClick]
 * opens the full player.
 */
@Composable
fun AppFloatingNavBar(
  navigationItems: List<Screens>,
  currentRoute: String?,
  onItemClick: (Screens, Boolean) -> Unit,
  scrollConnection: FloatingTabBarScrollConnection,
  modifier: Modifier = Modifier,
  pureBlack: Boolean = false,
  showPlayerAccessory: Boolean = false,
  onAccessoryClick: () -> Unit = {},
  accessoryMotionModifier: Modifier = Modifier,
  onMusicRecognitionClick: (() -> Unit)? = null,
  musicRecognitionContentDescription: String = "",
  onSearchLongClick: (() -> Unit)? = null,
) {
  val haptics = LocalHapticFeedback.current
  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val isCyberpunk = MaterialTheme.isCyberpunkTheme
  val cyber = MaterialTheme.cyberpunk
  val glassConfig = LocalGlassEffectConfig.current
  val useGlass = !isNothing && !isCyberpunk && glassConfig.isEnabledFor(GlassComponent.NAV_BAR)
  val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f

  val backgroundColor =
    when {
      isCyberpunk -> cyber.surface1
      isNothing -> tokens.surface1
      useGlass -> Color.Transparent
      pureBlack -> Color.Black
      else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

  val adaptiveTextColor =
    if (glassConfig.textColor.isSpecified) {
      glassConfig.textColor
    } else if (isLightSurface) {
      Color.Black
    } else {
      Color.White
    }

  val selectedContentColor =
    when {
      isCyberpunk -> cyber.accentCyan
      isNothing -> tokens.textPrimary
      useGlass -> adaptiveTextColor
      pureBlack -> Color.White
      else -> MaterialTheme.colorScheme.primary
    }

  val unselectedContentColor =
    when {
      isCyberpunk -> cyber.textSecondary
      isNothing -> tokens.textSecondary
      useGlass -> adaptiveTextColor.copy(alpha = 0.65f)
      pureBlack -> Color.White.copy(alpha = 0.65f)
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  val subtleGlassBorderColor =
    if (isLightSurface) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)

  val isPowerSaveMode = echo.music.iad1tya.ui.utils.LocalIsPowerSaveMode.current
  val navPlayerConnection = LocalPlayerConnection.current
  val navMediaMetadata = navPlayerConnection?.mediaMetadata?.collectAsState()?.value
  val rawDockArtTint by
    rememberDominantArtworkColor(
      artworkUrl = navMediaMetadata?.thumbnailUrl,
      fallbackColor = Color.Transparent,
      enabled = showPlayerAccessory && !isNothing && !isCyberpunk,
    )
  val miniEdgeTint =
    if (rawDockArtTint != Color.Transparent) {
      Color(clampAmbientGlowRgb(rawDockArtTint.toArgb(), 0.36f))
    } else {
      Color.Transparent
    }

  val dockShape = ColorOS17Tokens.PillShape
  val tabBarContentModifier =
    when {
      isCyberpunk -> Modifier.border(1.dp, cyber.glowBorder, cyber.cardShape)
      isNothing -> Modifier.border(1.dp, tokens.border, dockShape)
      useGlass ->
        Modifier.liquidGlass(
            config = glassConfig,
            shape = dockShape,
            applyHighlight = false,
          )
          .luminousGlassSurface(
            shape = dockShape,
            glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
            clipContent = false,
          )
      else ->
        Modifier.luminousGlassSurface(
          shape = dockShape,
          glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
          clipContent = false,
        )
    }

  val inlineAccessoryShape = ColorOS17Tokens.PillShape
  val expandedAccessoryShape = ColorOS17Tokens.CardShape

  val inlineAccessorySurfaceModifier =
    when {
      isCyberpunk -> Modifier.border(1.dp, cyber.glowBorder, cyber.cardShape)
      isNothing -> Modifier.border(1.dp, tokens.border, inlineAccessoryShape)
      useGlass ->
        Modifier.liquidGlass(
            config = glassConfig,
            shape = inlineAccessoryShape,
            applyHighlight = false,
          )
          .luminousGlassSurface(
            shape = inlineAccessoryShape,
            glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
            accentTint = miniEdgeTint,
            clipContent = false,
          )
      else ->
        Modifier.luminousGlassSurface(
          shape = inlineAccessoryShape,
          glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
          accentTint = miniEdgeTint,
          clipContent = false,
        )
    }

  val expandedAccessorySurfaceModifier =
    when {
      isCyberpunk -> Modifier.border(1.dp, cyber.glowBorder, cyber.cardShape)
      isNothing -> Modifier.border(1.dp, tokens.border, expandedAccessoryShape)
      useGlass ->
        Modifier.liquidGlass(
            config = glassConfig,
            shape = expandedAccessoryShape,
            applyHighlight = false,
          )
          .luminousGlassSurface(
            shape = expandedAccessoryShape,
            glassAlpha = ColorOS17Tokens.GLASS_ALPHA_SUBTLE,
            accentTint = miniEdgeTint,
            clipContent = false,
          )
      else ->
        Modifier.luminousGlassSurface(
          shape = expandedAccessoryShape,
          glassAlpha = ColorOS17Tokens.GLASS_ALPHA_CARD,
          accentTint = miniEdgeTint,
          clipContent = false,
        )
    }

  val selectedTabKey =
    navigationItems
      .firstOrNull { screen -> isRouteSelected(currentRoute, screen.route, navigationItems) }
      ?.route

  val searchScreen = navigationItems.firstOrNull { it == Screens.Search }
  val tabScreens = remember(navigationItems) { navigationItems.filter { it != Screens.Search } }

  val accessoryContentColor =
    when {
      isCyberpunk -> cyber.textPrimary
      isNothing -> tokens.textPrimary
      useGlass -> adaptiveTextColor
      pureBlack -> Color.White
      else -> MaterialTheme.colorScheme.onSurface
    }
  val inlineAccessory:
    (@Composable
    SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
    if (showPlayerAccessory) {
      { accessoryModifier, _ ->
        FloatingMiniPlayer(
          isInline = true,
          contentColor = accessoryContentColor,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onAccessoryClick()
          },
          modifier =
            accessoryModifier
              .then(accessoryMotionModifier)
              .then(inlineAccessorySurfaceModifier),
        )
      }
    } else {
      null
    }
  val expandedAccessory:
    (@Composable
    SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
    if (showPlayerAccessory) {
      { accessoryModifier, _ ->
        FloatingMiniPlayer(
          isInline = false,
          contentColor = accessoryContentColor,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onAccessoryClick()
          },
          modifier =
            accessoryModifier
              .fillMaxWidth()
              .then(accessoryMotionModifier)
              .then(expandedAccessorySurfaceModifier),
        )
      }
    } else {
      null
    }

  FloatingTabBar(
    selectedTabKey = selectedTabKey,
    scrollConnection = scrollConnection,
    modifier = modifier,
    tabBarContentModifier = tabBarContentModifier,
    inlineAccessory = inlineAccessory,
    expandedAccessory = expandedAccessory,
    shapes =
      FloatingTabBarDefaults.shapes(
        accessoryShape =
          when {
            isCyberpunk -> cyber.cardShape
            isNothing -> RoundedCornerShape(100)
            else -> expandedAccessoryShape
          },
      ),
    colors =
      FloatingTabBarDefaults.colors(
        backgroundColor = backgroundColor,
        accessoryBackgroundColor =
          if (isNothing) {
            if (tokens.isDark) tokens.canvas else tokens.surface1
          } else {
            backgroundColor
          },
      ),
    elevations =
      if (isNothing || isPowerSaveMode) FloatingTabBarDefaults.elevations(0.dp, 0.dp)
      else FloatingTabBarDefaults.elevations(inlineElevation = 6.dp, expandedElevation = 10.dp),
    // The tab content lambdas are captured once per contentKey, so anything they
    // close over (selection, colors, recognition callback/label) must be part of the
    // key to avoid stale UI.
    contentKey =
      listOf(
        selectedTabKey,
        navigationItems,
        selectedContentColor,
        unselectedContentColor,
        onMusicRecognitionClick,
        musicRecognitionContentDescription,
        isNothing,
        isCyberpunk,
        accessoryMotionModifier,
      ),
  ) {
    tabScreens.forEach { screen ->
      if (screen == Screens.Library && onMusicRecognitionClick != null) {
        tab(
          key = "music_recognition",
          title = {
            Text(
              text = musicRecognitionContentDescription,
              color = unselectedContentColor,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          icon = {
            Icon(
              painter = painterResource(echo.music.iad1tya.R.drawable.mic),
              contentDescription = musicRecognitionContentDescription,
              tint = unselectedContentColor,
            )
          },
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onMusicRecognitionClick()
          },
        )
      }

      val isSelected = screen.route == selectedTabKey
      tab(
        key = screen.route,
        title = {
          Text(
            text =
              if (isNothing) stringResource(screen.titleId).uppercase()
              else stringResource(screen.titleId),
            color = if (isSelected) selectedContentColor else unselectedContentColor,
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        icon = {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              painter =
                painterResource(if (isSelected) screen.iconIdActive else screen.iconIdInactive),
              contentDescription = stringResource(screen.titleId),
              tint = if (isSelected) selectedContentColor else unselectedContentColor,
            )
            if (isNothing && isSelected) {
              Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(NothingRed))
            }
          }
        },
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
          onItemClick(screen, isSelected)
        },
      )
    }

    searchScreen?.let { screen ->
      val isSelected = screen.route == selectedTabKey
      standaloneTab(
        key = screen.route,
        icon = {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              painter =
                painterResource(if (isSelected) screen.iconIdActive else screen.iconIdInactive),
              contentDescription = stringResource(screen.titleId),
              tint = if (isSelected) selectedContentColor else unselectedContentColor,
            )
            if (isNothing && isSelected) {
              Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(NothingRed))
            }
          }
        },
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
          onItemClick(screen, isSelected)
        },
        onLongClick = onSearchLongClick,
      )
    }
  }
}
