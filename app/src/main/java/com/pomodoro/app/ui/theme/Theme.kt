package com.pomodoro.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary              = Tomato700,
    onPrimary            = Color.White,
    primaryContainer     = Tomato50,
    onPrimaryContainer   = Tomato900,
    secondary            = BreakGreen,
    onSecondary          = Color.White,
    secondaryContainer   = BreakGreen200,
    onSecondaryContainer = BreakGreen,
    tertiary             = AmberWarn,
    onTertiary           = Color.White,
    tertiaryContainer    = AmberWarn200,
    background           = WarmWhite,
    onBackground         = WarmGray700,
    surface              = WarmWhite,
    onSurface            = WarmGray700,
    surfaceVariant       = WarmGray50,
    onSurfaceVariant     = WarmGray500,
    outline              = WarmGray100,
    error                = Tomato500,
)

private val DarkColorScheme = darkColorScheme(
    primary              = Tomato400,
    onPrimary            = Tomato900,
    primaryContainer     = Tomato800,
    onPrimaryContainer   = Tomato100,
    secondary            = BreakGreen200,
    onSecondary          = BreakGreen,
    secondaryContainer   = Color(0xFF1B5E20),
    onSecondaryContainer = BreakGreen200,
    tertiary             = AmberWarn200,
    onTertiary           = AmberWarn,
    tertiaryContainer    = Color(0xFF4A3000),
    background           = DarkBg,
    onBackground         = Color(0xFFF5EDEC),
    surface              = DarkSurface,
    onSurface            = Color(0xFFF5EDEC),
    surfaceVariant       = DarkCard,
    onSurfaceVariant     = WarmGray300,
    outline              = DarkElevated,
    error                = Tomato400,
)

@Composable
fun PomodoroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography  = Typography,
        content     = content
    )
}
