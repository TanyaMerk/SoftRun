package com.example.soft_run.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Sage,
    onPrimaryContainer = DeepForest,
    secondary = Color(0xFF50665A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7F2EA),
    onSecondaryContainer = Color(0xFF123C36),
    tertiary = Copper,
    onTertiary = Color.White,
    tertiaryContainer = Peach,
    onTertiaryContainer = Color(0xFF341400),
    background = WarmIvory,
    onBackground = Color(0xFF102D32),
    surface = Color.White,
    onSurface = Color(0xFF102D32),
    surfaceVariant = Color(0xFFE7F2EA),
    onSurfaceVariant = Color(0xFF647471),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAF7),
    surfaceContainerHigh = Color(0xFFE7F2EA),
    outline = Color(0xFF707C72),
    outlineVariant = Color(0xFFD8E3DC)
)

private val DarkColorScheme = darkColorScheme(
    primary = Sage,
    onPrimary = DeepForest,
    primaryContainer = Forest,
    onPrimaryContainer = Color(0xFFD4EFE0),
    secondary = Color(0xFFB6CDBD),
    onSecondary = Color(0xFF22382B),
    secondaryContainer = Color(0xFF164A45),
    onSecondaryContainer = Color(0xFFC5F5EC),
    tertiary = Color(0xFFFFB782),
    onTertiary = Color(0xFF512700),
    tertiaryContainer = Color(0xFF733C18),
    onTertiaryContainer = Peach,
    background = Color(0xFF101C18),
    onBackground = Color(0xFFE0E8DE),
    surface = Color(0xFF101C18),
    onSurface = Color(0xFFE0E8DE),
    surfaceVariant = Color(0xFF3E4B43),
    onSurfaceVariant = Color(0xFFD8E3DC),
    surfaceContainer = Color(0xFF1D2B25),
    surfaceContainerLow = Color(0xFF17251F),
    surfaceContainerHigh = Color(0xFF27362E),
    outline = Color(0xFF8D9B90),
    outlineVariant = Color(0xFF3E4B43)
)

@Composable
fun Soft_RunTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) {
        CyclePalette(Color(0xFF1D2B25), Color(0xFFE0E8DE), Color(0xFF254D4B), Color(0xFFD3EFED))
    } else {
        CyclePalette(WarmIvory, Color(0xFF102D32), Color(0xFFE7F2EA), Color(0xFF073F34))
    }
    CompositionLocalProvider(LocalCyclePalette provides palette) {
      MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp)),
        content = content
      )
    }
}

