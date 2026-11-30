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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightTint,
    onPrimaryContainer = EmeraldDark,
    secondary = NavyHeader,
    onSecondary = Color.White,
    secondaryContainer = BlueTint,
    onSecondaryContainer = NavyDeep,
    tertiary = AmberAccent,
    onTertiary = Color.White,
    background = SurfaceCanvas,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCanvas,
    onSurfaceVariant = TextSecondary,
    outline = DividerSubtle,
    error = RedAccent,
    onError = Color.White,
    errorContainer = RedTint,
    onErrorContainer = CriticalRedText
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF042612),
    primaryContainer = Color(0xFF0E4524),
    onPrimaryContainer = Color(0xFFB8F5CD),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF081E33),
    secondaryContainer = NavyContainer,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFFBBF24),
    background = DarkSurfaceCanvas,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkCard,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1C2D42),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283B52),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun StockBillingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
