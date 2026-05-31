package com.akeem.voidapp.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object VoidColors {
    val Background = Color(0xFF050509)
    val BackgroundSoft = Color(0xFF101018)
    val Accent = Color(0xFF16F3FF)
    val AccentBlue = Color(0xFF2D7DFF)
    val Text = Color.White.copy(alpha = 0.95f)
    val SecondaryText = Color.White.copy(alpha = 0.62f)
    val Panel = Color.White.copy(alpha = 0.08f)
    val PanelStrong = Color.White.copy(alpha = 0.13f)
    val Error = Color(0xFFFF5A7A)
}

private val VoidColorScheme: ColorScheme = darkColorScheme(
    primary = VoidColors.Accent,
    secondary = VoidColors.AccentBlue,
    background = VoidColors.Background,
    surface = VoidColors.BackgroundSoft,
    onPrimary = Color.Black,
    onBackground = VoidColors.Text,
    onSurface = VoidColors.Text,
    error = VoidColors.Error,
)

@Composable
fun VoidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoidColorScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}
