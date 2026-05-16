package com.pomodoro.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

val WearPomodoroRed = Color(0xFFE53935)
val WearPomodoroRedDark = Color(0xFFB71C1C)
val WearPomodoroGreen = Color(0xFF43A047)
val WearPomodoroBlue = Color(0xFF1E88E5)

private val WearColorPalette = Colors(
    primary = WearPomodoroRed,
    primaryVariant = WearPomodoroRedDark,
    secondary = WearPomodoroGreen,
    secondaryVariant = WearPomodoroGreen,
    background = Color.Black,
    surface = Color(0xFF1C1C1E),
    error = WearPomodoroRed,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFAAAAAA),
    onError = Color.White
)

@Composable
fun WearPomodoroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = WearColorPalette,
        content = content
    )
}
