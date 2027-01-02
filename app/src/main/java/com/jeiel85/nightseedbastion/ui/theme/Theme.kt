package com.jeiel85.nightseedbastion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Colors = darkColorScheme(primary = Night.Bone, onPrimary = Night.Ink, secondary = Night.Moon, onSecondary = Night.Ink, background = Night.Ink, onBackground = Night.Bone, surface = Night.Ink, onSurface = Night.Bone, error = Night.Garnet)

/** The game is always night-coloured; it does not follow the light theme of the system. */
@Composable
fun BastionTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Colors, typography = Typography, content = content)
