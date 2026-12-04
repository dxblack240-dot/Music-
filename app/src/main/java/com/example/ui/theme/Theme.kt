package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class MusicThemeMode(val label: String) {
    DARK("Gelap"),
    LIGHT("Terang"),
    SYSTEM("Sistem")
}

enum class MusicAccentPreset(val label: String, val color: Color) {
    CRIMSON("Crimson", IosCrimson),
    INDIGO("Indigo", IosIndigo),
    AMBER("Amber", IosAmber),
    MINT("Mint", IosMint)
}

private fun buildDarkColorScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = DarkPrimaryText,
    secondary = IosIndigo,
    onSecondary = Color.White,
    secondaryContainer = MidnightSurfaceElevated,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = IosAmber,
    onTertiary = Color.Black,
    tertiaryContainer = MidnightSurfaceElevated,
    onTertiaryContainer = DarkPrimaryText,
    background = MidnightBg,
    onBackground = DarkPrimaryText,
    surface = MidnightSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = DarkSecondaryText,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineHairline,
    error = SystemRedDestructive,
    onError = Color.White,
    errorContainer = SystemRedDestructive.copy(alpha = 0.18f),
    onErrorContainer = SystemRedDestructive
)

private fun buildLightColorScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.15f),
    onPrimaryContainer = LightPrimaryText,
    secondary = IosIndigo,
    onSecondary = Color.White,
    secondaryContainer = AlabasterSurfaceElevated,
    onSecondaryContainer = LightPrimaryText,
    tertiary = IosAmber,
    onTertiary = Color.Black,
    tertiaryContainer = AlabasterSurfaceElevated,
    onTertiaryContainer = LightPrimaryText,
    background = AlabasterBg,
    onBackground = LightPrimaryText,
    surface = AlabasterSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = AlabasterSurfaceElevated,
    onSurfaceVariant = LightSecondaryText,
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineHairline,
    error = SystemRedDestructiveLight,
    onError = Color.White,
    errorContainer = SystemRedDestructiveLight.copy(alpha = 0.14f),
    onErrorContainer = SystemRedDestructiveLight
)

private val AuraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AuraMusicTheme(
    themeMode: MusicThemeMode = MusicThemeMode.DARK,
    dynamicColor: Boolean = false,
    accentPreset: MusicAccentPreset = MusicAccentPreset.CRIMSON,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        MusicThemeMode.SYSTEM -> isSystemInDarkTheme()
        MusicThemeMode.LIGHT -> false
        MusicThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkColorScheme(accentPreset.color)
        else -> buildLightColorScheme(accentPreset.color)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraTypography,
        shapes = AuraShapes,
        content = content
    )
}
