package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.example.data.repository.AppThemeMode

@Immutable
data class DeenColors(
    val background: Color,
    val groupedBackground: Color,
    val card: Color,
    val tonalFill: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val destructive: Color,
    val isDark: Boolean,
    val isSepia: Boolean = false
)

val LocalDeenColors = staticCompositionLocalOf {
    DeenColors(
        background = DarkBackground,
        groupedBackground = DarkSurface,
        card = DarkSurfaceRaised,
        tonalFill = DarkSurfaceTonal,
        hairline = DarkHairline,
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textTertiary = DarkTextTertiary,
        accent = DarkAccent,
        accentSoft = DarkAccentContainer,
        onAccent = DarkOnAccent,
        destructive = DestructiveRedDark,
        isDark = true,
        isSepia = false
    )
}

val LocalArabicFontFamily = staticCompositionLocalOf<FontFamily> { AmiriFont }

val LocalArabicLineSpacing = staticCompositionLocalOf { ArabicLineSpacing.NORMAL.multiplier }

object DeenTheme {
    val colors: DeenColors
        @Composable get() = LocalDeenColors.current

    val arabicFont: FontFamily
        @Composable get() = LocalArabicFontFamily.current

    val arabicLineSpacing: Float
        @Composable get() = LocalArabicLineSpacing.current
}

private val LightDeenColors = DeenColors(
    background = LightBackground,
    groupedBackground = LightSurface,
    card = LightSurfaceRaised,
    tonalFill = LightSurfaceTonal,
    hairline = LightHairline,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    accent = LightAccent,
    accentSoft = LightAccentContainer,
    onAccent = LightOnAccent,
    destructive = DestructiveRed,
    isDark = false,
    isSepia = false
)

private val SepiaDeenColors = DeenColors(
    background = SepiaBackground,
    groupedBackground = SepiaSurface,
    card = SepiaSurfaceRaised,
    tonalFill = SepiaSurfaceTonal,
    hairline = SepiaHairline,
    textPrimary = SepiaTextPrimary,
    textSecondary = SepiaTextSecondary,
    textTertiary = SepiaTextTertiary,
    accent = SepiaAccent,
    accentSoft = SepiaAccentContainer,
    onAccent = SepiaOnAccent,
    destructive = DestructiveRed,
    isDark = false,
    isSepia = true
)

private val DarkDeenColors = DeenColors(
    background = DarkBackground,
    groupedBackground = DarkSurface,
    card = DarkSurfaceRaised,
    tonalFill = DarkSurfaceTonal,
    hairline = DarkHairline,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    accent = DarkAccent,
    accentSoft = DarkAccentContainer,
    onAccent = DarkOnAccent,
    destructive = DestructiveRedDark,
    isDark = true,
    isSepia = false
)

private val LightMaterialScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightOnAccent,
    primaryContainer = LightAccentContainer,
    onPrimaryContainer = LightAccent,
    secondary = LightAccent,
    onSecondary = LightOnAccent,
    secondaryContainer = LightSurfaceTonal,
    onSecondaryContainer = LightTextPrimary,
    tertiary = LightAccent,
    onTertiary = LightOnAccent,
    background = LightSurface,
    onBackground = LightTextPrimary,
    surface = LightBackground,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceTonal,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurfaceRaised,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceTonal,
    surfaceContainerHighest = LightHairline,
    outline = LightHairline,
    outlineVariant = LightHairline,
    error = DestructiveRed
)

private val SepiaMaterialScheme = lightColorScheme(
    primary = SepiaAccent,
    onPrimary = SepiaOnAccent,
    primaryContainer = SepiaAccentContainer,
    onPrimaryContainer = SepiaAccent,
    secondary = SepiaAccent,
    onSecondary = SepiaOnAccent,
    secondaryContainer = SepiaSurfaceTonal,
    onSecondaryContainer = SepiaTextPrimary,
    tertiary = SepiaAccent,
    onTertiary = SepiaOnAccent,
    background = SepiaSurface,
    onBackground = SepiaTextPrimary,
    surface = SepiaBackground,
    onSurface = SepiaTextPrimary,
    surfaceVariant = SepiaSurfaceTonal,
    onSurfaceVariant = SepiaTextSecondary,
    surfaceContainerLowest = SepiaSurfaceRaised,
    surfaceContainerLow = SepiaBackground,
    surfaceContainer = SepiaSurface,
    surfaceContainerHigh = SepiaSurfaceTonal,
    surfaceContainerHighest = SepiaHairline,
    outline = SepiaHairline,
    outlineVariant = SepiaHairline,
    error = DestructiveRed
)

private val DarkMaterialScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = DarkAccentContainer,
    onPrimaryContainer = DarkAccent,
    secondary = DarkAccent,
    onSecondary = DarkOnAccent,
    secondaryContainer = DarkSurfaceTonal,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkAccent,
    onTertiary = DarkOnAccent,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkBackground,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceTonal,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkBackground,
    surfaceContainer = DarkSurfaceRaised,
    surfaceContainerHigh = DarkSurfaceTonal,
    surfaceContainerHighest = DarkHairline,
    outline = DarkHairline,
    outlineVariant = DarkHairline,
    error = DestructiveRedDark
)

@Composable
fun DeenSpaceTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    fontFamily: AppFontFamily = AppFontFamily.PLUS_JAKARTA_SANS,
    arabicScriptFont: ArabicScriptFont = ArabicScriptFont.AMIRI,
    arabicLineSpacing: ArabicLineSpacing = ArabicLineSpacing.NORMAL,
    content: @Composable () -> Unit
) {
    val deenColors = when (themeMode) {
        AppThemeMode.LIGHT -> LightDeenColors
        AppThemeMode.SEPIA -> SepiaDeenColors
        AppThemeMode.DARK -> DarkDeenColors
    }
    val materialScheme = when (themeMode) {
        AppThemeMode.LIGHT -> LightMaterialScheme
        AppThemeMode.SEPIA -> SepiaMaterialScheme
        AppThemeMode.DARK -> DarkMaterialScheme
    }
    val typography = remember(fontFamily) {
        buildTypography(fontFamily.fontFamily)
    }

    CompositionLocalProvider(
        LocalDeenColors provides deenColors,
        LocalArabicFontFamily provides arabicScriptFont.fontFamily,
        LocalArabicLineSpacing provides arabicLineSpacing.multiplier
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            content = content
        )
    }
}
