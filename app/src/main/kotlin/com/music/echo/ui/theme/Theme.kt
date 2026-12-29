package echo.music.iad1tya.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score
import echo.music.iad1tya.constants.AppFont
import echo.music.iad1tya.constants.SelectedFontKey
import echo.music.iad1tya.utils.rememberPreference

val DefaultThemeColor = ColorOS17Tokens.LuminousAccent

fun resolveAppFontFamily(selectedFontValue: String, customFontPathValue: String): FontFamily {
  return when (AppFont.fromValue(selectedFontValue)) {
    AppFont.SYSTEM -> FontFamily.Default
    AppFont.GOOGLE_SANS -> GoogleSansFontFamily
    AppFont.SANS_FLEX -> SansFlexFontFamily
    AppFont.OUTFIT -> OutfitFontFamily
    AppFont.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
    AppFont.CUSTOM -> {
      try {
        if (customFontPathValue.isNotEmpty() && java.io.File(customFontPathValue).exists()) {
          val typeface = android.graphics.Typeface.createFromFile(customFontPathValue)
          FontFamily(androidx.compose.ui.text.font.Typeface(typeface))
        } else {
          FontFamily.Default
        }
      } catch (_: Exception) {
        FontFamily.Default
      }
    }
  }
}

private fun luminousGlassDarkColorScheme(): ColorScheme =
  androidx.compose.material3.darkColorScheme(
    primary = DefaultThemeColor,
    onPrimary = Color.White,
    primaryContainer = DefaultThemeColor.copy(alpha = 0.22f),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFE5E5EA),
    onSecondary = Color(0xFF111111),
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color.White,
    tertiary = DefaultThemeColor,
    onTertiary = Color.White,
    background = ColorOS17Tokens.AmoledBase,
    onBackground = Color.White,
    surface = ColorOS17Tokens.AmoledBase,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLowest = ColorOS17Tokens.AmoledBase,
    surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = Color(0xFF161618),
    surfaceContainerHigh = Color(0xFF1C1C1E),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF2C2C2E),
    error = DefaultThemeColor,
    onError = Color.White,
  )

private fun luminousGlassLightColorScheme(): ColorScheme =
  androidx.compose.material3.lightColorScheme(
    primary = ColorOS17Tokens.LuminousAccentLight,
    onPrimary = Color.White,
    primaryContainer = DefaultThemeColor.copy(alpha = 0.14f),
    onPrimaryContainer = Color(0xFFB81D32),
    secondary = Color(0xFF1C1C1E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E5EA),
    onSecondaryContainer = Color(0xFF111111),
    tertiary = DefaultThemeColor,
    onTertiary = Color.White,
    background = Color.White,
    onBackground = Color(0xFF111111),
    surface = Color.White,
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF636366),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7FA),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFEBEBF0),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA),
    error = DefaultThemeColor,
    onError = Color.White,
  )

@Composable
fun echomusicTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  pureBlack: Boolean = false,
  isMonochrome: Boolean = false,
  isNothingTheme: Boolean = false,
  isCyberpunkTheme: Boolean = false,
  themeColor: Color = DefaultThemeColor,
  content: @Composable () -> Unit,
) {
  val selectedFontValue by rememberPreference(SelectedFontKey, AppFont.SYSTEM.value)
  val customFontPathValue by rememberPreference(echo.music.iad1tya.constants.CustomFontPathKey, "")

  val brandFont =
    remember(selectedFontValue, customFontPathValue) {
      resolveAppFontFamily(selectedFontValue, customFontPathValue)
    }

  val baseColorScheme =
    if (isCyberpunkTheme) {
      remember(darkTheme) { cyberpunkColorScheme(darkTheme) }
    } else if (isNothingTheme) {
      remember(darkTheme) { nothingColorScheme(darkTheme) }
    } else if (isMonochrome) {
      val dynamicMono =
        rememberDynamicColorScheme(
          seedColor = Color(0xFF808080),
          isDark = darkTheme,
          specVersion = ColorSpec.SpecVersion.SPEC_2025,
          style = PaletteStyle.Monochrome,
        )
      remember(dynamicMono) { dynamicMono.toGrayscaleColorScheme() }
    } else if (themeColor == DefaultThemeColor) {
      remember(darkTheme) {
        if (darkTheme) luminousGlassDarkColorScheme() else luminousGlassLightColorScheme()
      }
    } else {
      rememberDynamicColorScheme(
        seedColor = themeColor,
        isDark = darkTheme,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = PaletteStyle.TonalSpot,
      )
    }

  val colorScheme =
    remember(
      baseColorScheme,
      pureBlack,
      darkTheme,
      isMonochrome,
      isNothingTheme,
      isCyberpunkTheme,
    ) {
      if (!isNothingTheme && !isCyberpunkTheme && darkTheme && pureBlack) {
        baseColorScheme.pureBlack(true)
      } else {
        baseColorScheme
      }
    }

  val nothingTokens =
    remember(darkTheme) {
      if (darkTheme) NothingDarkTokens else NothingLightTokens
    }
  val cyberpunkTokens =
    remember(darkTheme) {
      if (darkTheme) CyberpunkDarkTokens else CyberpunkLightTokens
    }

  val activeTypography =
    remember(isNothingTheme, isCyberpunkTheme, brandFont) {
      when {
        isCyberpunkTheme -> cyberpunkTypography()
        isNothingTheme -> nothingTypography()
        else -> getTypography(brandFont)
      }
    }

  val activeShapes =
    remember(isCyberpunkTheme, isNothingTheme) {
      when {
        isCyberpunkTheme -> cyberpunkShapes()
        isNothingTheme -> nothingShapes()
        else ->
          androidx.compose.material3.Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            small = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            large = ColorOS17Tokens.CardShape,
            extraLarge = ColorOS17Tokens.FloatingSheetShape,
          )
      }
    }

  CompositionLocalProvider(
    LocalIsNothingTheme provides isNothingTheme,
    LocalNothingTokens provides nothingTokens,
    LocalIsCyberpunkTheme provides isCyberpunkTheme,
    LocalCyberpunkTokens provides cyberpunkTokens,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = activeTypography,
      shapes = activeShapes,
      content = content,
    )
  }
}

fun Bitmap.extractThemeColor(): Color {
  val colorsToPopulation =
    Palette.from(this).maximumColorCount(8).generate().swatches.associate {
      it.rgb to it.population
    }
  val rankedColors = Score.score(colorsToPopulation)
  return Color(rankedColors.first())
}

fun ColorScheme.pureBlack(apply: Boolean) =
  if (apply)
    copy(
      surface = Color.Black,
      background = Color.Black,
      surfaceContainerLowest = Color.Black,
      surfaceContainerLow = Color(0xFF0C0C0C),
      surfaceContainer = Color(0xFF141414),
      surfaceContainerHigh = Color(0xFF1B1B1B),
      surfaceContainerHighest = Color(0xFF222222),
    )
  else this

fun ColorScheme.toGrayscaleColorScheme(): ColorScheme {
  fun convert(color: Color): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = 0f
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl)).copy(alpha = color.alpha)
  }

  return copy(
    primary = convert(primary),
    onPrimary = convert(onPrimary),
    primaryContainer = convert(primaryContainer),
    onPrimaryContainer = convert(onPrimaryContainer),
    inversePrimary = convert(inversePrimary),
    secondary = convert(secondary),
    onSecondary = convert(onSecondary),
    secondaryContainer = convert(secondaryContainer),
    onSecondaryContainer = convert(onSecondaryContainer),
    tertiary = convert(tertiary),
    onTertiary = convert(onTertiary),
    tertiaryContainer = convert(tertiaryContainer),
    onTertiaryContainer = convert(onTertiaryContainer),
    background = convert(background),
    onBackground = convert(onBackground),
    surface = convert(surface),
    onSurface = convert(onSurface),
    surfaceVariant = convert(surfaceVariant),
    onSurfaceVariant = convert(onSurfaceVariant),
    surfaceTint = convert(surfaceTint),
    inverseSurface = convert(inverseSurface),
    inverseOnSurface = convert(inverseOnSurface),
    error = convert(error),
    onError = convert(onError),
    errorContainer = convert(errorContainer),
    onErrorContainer = convert(onErrorContainer),
    outline = convert(outline),
    outlineVariant = convert(outlineVariant),
    scrim = convert(scrim),
    surfaceBright = convert(surfaceBright),
    surfaceDim = convert(surfaceDim),
    surfaceContainer = convert(surfaceContainer),
    surfaceContainerHigh = convert(surfaceContainerHigh),
    surfaceContainerHighest = convert(surfaceContainerHighest),
    surfaceContainerLow = convert(surfaceContainerLow),
    surfaceContainerLowest = convert(surfaceContainerLowest),
  )
}

val ColorSaver =
  object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)

    override fun SaverScope.save(value: Color): Int = value.toArgb()
  }
