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
    primary = ColorOS17Tokens.LuminousAccent,
    onPrimary = Color(0xFF001420),
    primaryContainer = ColorOS17Tokens.LuminousAccent.copy(alpha = 0.20f),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFE2E8F0),
    onSecondary = Color(0xFF0B0E14),
    secondaryContainer = Color(0xFF1A1D24),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF7DD3FC),
    onTertiary = Color(0xFF001420),
    background = ColorOS17Tokens.AmoledBase,
    onBackground = Color(0xFFF8FAFC),
    surface = ColorOS17Tokens.AmoledBase,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF12141A),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = ColorOS17Tokens.AmoledBase,
    surfaceContainerLow = Color(0xFF0B0D11),
    surfaceContainer = Color(0xFF11141A),
    surfaceContainerHigh = Color(0xFF171B23),
    surfaceContainerHighest = Color(0xFF1E232D),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E242E),
    error = Color(0xFFFB7185),
    onError = Color(0xFF1A0006),
  )

private fun luminousGlassLightColorScheme(): ColorScheme =
  androidx.compose.material3.lightColorScheme(
    primary = ColorOS17Tokens.LuminousAccentLight,
    onPrimary = Color.White,
    primaryContainer = ColorOS17Tokens.LuminousAccentLight.copy(alpha = 0.14f),
    onPrimaryContainer = Color(0xFF075985),
    secondary = Color(0xFF0F172A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = ColorOS17Tokens.LuminousAccent,
    onTertiary = Color(0xFF001420),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF6F8FC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFDCE5EF),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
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
