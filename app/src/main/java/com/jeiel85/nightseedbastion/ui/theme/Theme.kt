package com.jeiel85.nightseedbastion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NightColors = darkColorScheme(
    primary = Night.Moon,
    onPrimary = Night.Ink,
    secondary = Night.Moonlight,
    onSecondary = Night.Ink,
    tertiary = Night.Ember,
    background = Night.Ink,
    onBackground = Night.Text,
    surface = Night.Panel,
    onSurface = Night.Text,
    error = Night.Blood,
)

/** The game is always night-coloured; it does not follow the system light theme. */
@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NightColors, typography = Typography, content = content)
}
