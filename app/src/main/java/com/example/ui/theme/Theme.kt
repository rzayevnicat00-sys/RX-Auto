package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.ThemeMode

private val RxDarkColorScheme = darkColorScheme(
    primary = RxRed,
    onPrimary = Color.White,
    primaryContainer = RxRedContainerDark,
    onPrimaryContainer = Color(0xFFFFB4B4),
    secondary = Metallic300,
    onSecondary = Graphite950,
    secondaryContainer = Graphite800,
    onSecondaryContainer = PureWhite,
    tertiary = StatusEmerald,
    onTertiary = Graphite950,
    tertiaryContainer = StatusEmeraldBgDark,
    onTertiaryContainer = Color(0xFF6EE7B7),
    background = Graphite950,
    onBackground = PureWhite,
    surface = Graphite900,
    onSurface = PureWhite,
    surfaceVariant = Graphite850,
    onSurfaceVariant = Metallic400,
    surfaceContainerLowest = Graphite950,
    surfaceContainerLow = Graphite900,
    surfaceContainer = Graphite850,
    surfaceContainerHigh = Graphite800,
    surfaceContainerHighest = Graphite700,
    outline = Graphite700,
    outlineVariant = Graphite800,
    error = RxRedBright,
    onError = Color.White,
    errorContainer = RxRedContainerDark,
    onErrorContainer = Color(0xFFFFC1C1)
)

private val RxLightColorScheme = lightColorScheme(
    primary = RxRed,
    onPrimary = Color.White,
    primaryContainer = RxRedContainerLight,
    onPrimaryContainer = RxRedDeep,
    secondary = Graphite800,
    onSecondary = Color.White,
    secondaryContainer = Metallic100,
    onSecondaryContainer = Graphite900,
    tertiary = Color(0xFF047857),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = Color(0xFFF3F4F6),
    onBackground = Graphite950,
    surface = PureWhiteSurface,
    onSurface = Graphite950,
    surfaceVariant = Metallic100,
    onSurfaceVariant = Color(0xFF525B6C),
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainer = Color(0xFFF0F2F5),
    surfaceContainerHigh = Color(0xFFE6E9EF),
    surfaceContainerHighest = Metallic200,
    outline = Color(0xFFCFD5DF),
    outlineVariant = Metallic100,
    error = RxRedDeep,
    onError = Color.White,
    errorContainer = RxRedContainerLight,
    onErrorContainer = RxRedDeep
)

val RxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun RxAutoTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) RxDarkColorScheme else RxLightColorScheme,
        typography = Typography,
        shapes = RxShapes,
        content = content
    )
}
