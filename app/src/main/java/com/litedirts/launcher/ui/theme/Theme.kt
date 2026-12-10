package com.litedirts.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LitedirtDarkScheme = darkColorScheme(
    primary = NebulaAccent,
    onPrimary = Color.White,
    primaryContainer = NebulaAccentContainer,
    onPrimaryContainer = NebulaAccentBright,
    secondary = NebulaAccentBright,
    onSecondary = NebulaBg,
    background = NebulaBg,
    onBackground = NebulaTextPrimary,
    surface = NebulaSurface,
    onSurface = NebulaTextPrimary,
    surfaceVariant = NebulaSurfaceElevated,
    onSurfaceVariant = NebulaTextSecondary,
    outline = NebulaBorder,
    error = NebulaError,
    onError = Color.Black,
    errorContainer = Color(0xFF441820),
    onErrorContainer = NebulaError
)

@Composable
fun LitedirtTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LitedirtDarkScheme,
        typography = LitedirtTypography,
        content = content
    )
}
