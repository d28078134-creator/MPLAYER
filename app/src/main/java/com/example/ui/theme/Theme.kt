package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class AccentPalette(
    val primary: Color,
    val container: Color,
    val tertiary: Color
)

fun getAccentPalette(accent: String): AccentPalette {
    return when (accent.lowercase()) {
        "ocean", "blue" -> AccentPalette(
            primary = Color(0xFF38BDF8),
            container = Color(0xFF0284C7),
            tertiary = Color(0xFF0EA5E9)
        )
        "purple" -> AccentPalette(
            primary = Color(0xFFA855F7),
            container = Color(0xFF7E22CE),
            tertiary = Color(0xFFC084FC)
        )
        "red" -> AccentPalette(
            primary = Color(0xFFEF4444),
            container = Color(0xFFB91C1C),
            tertiary = Color(0xFFF87171)
        )
        "orange" -> AccentPalette(
            primary = Color(0xFFF97316),
            container = Color(0xFFC2410C),
            tertiary = Color(0xFFFB923C)
        )
        "amber", "gold" -> AccentPalette(
            primary = Color(0xFFF59E0B),
            container = Color(0xFFB45309),
            tertiary = Color(0xFFFBBF24)
        )
        else -> AccentPalette(
            primary = PrimaryGreen,
            container = PrimaryContainerGreen,
            tertiary = TertiaryGreen
        )
    }
}

@Composable
fun MyApplicationTheme(
    themeMode: String = "dark",
    accentColor: String = "green",
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode.lowercase()) {
        "light" -> false
        "system" -> isSystemDark
        else -> true
    }
    val isAmoled = themeMode.equals("amoled", ignoreCase = true)
    val accent = getAccentPalette(accentColor)

    val colorScheme = if (isDark) {
        val bg = if (isAmoled) Color(0xFF000000) else BackgroundDark
        val surf = if (isAmoled) Color(0xFF000000) else SurfaceDark
        darkColorScheme(
            primary = accent.primary,
            onPrimary = OnPrimary,
            primaryContainer = accent.container,
            onPrimaryContainer = OnPrimaryContainer,
            secondary = SecondaryText,
            onSecondary = surf,
            secondaryContainer = SecondaryContainer,
            onSecondaryContainer = OnSecondaryContainer,
            tertiary = accent.tertiary,
            onTertiary = OnPrimary,
            tertiaryContainer = TertiaryContainer,
            onTertiaryContainer = OnPrimaryContainer,
            background = bg,
            onBackground = OnBackground,
            surface = surf,
            onSurface = OnSurfaceWhite,
            surfaceVariant = SurfaceVariant,
            onSurfaceVariant = OnSurfaceVariant,
            surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else SurfaceContainerLowest,
            surfaceContainerLow = if (isAmoled) Color(0xFF0A0A0A) else SurfaceContainerLow,
            surfaceContainer = if (isAmoled) Color(0xFF121212) else SurfaceContainer,
            surfaceContainerHigh = if (isAmoled) Color(0xFF1E1E1E) else SurfaceContainerHigh,
            surfaceContainerHighest = SurfaceContainerHighest,
            surfaceBright = SurfaceBright,
            error = ErrorRed,
            onError = OnPrimary,
            errorContainer = ErrorContainerRed,
            onErrorContainer = OnErrorContainer,
            outline = OutlineMuted,
            outlineVariant = OutlineVariant
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.container,
            onPrimaryContainer = Color.White,
            secondary = Color(0xFF555555),
            onSecondary = Color.White,
            background = Color(0xFFF9F9FB),
            onBackground = Color(0xFF1A1A1A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF1A1A1A),
            surfaceContainer = Color(0xFFF0F0F3),
            surfaceContainerHigh = Color(0xFFE4E4E8),
            surfaceContainerHighest = Color(0xFFD6D6DC)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
