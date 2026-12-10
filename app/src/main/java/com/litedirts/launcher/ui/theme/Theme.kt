package com.litedirts.launcher.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LitedirtDarkScheme = darkColorScheme(
    primary = NebulaAccent,
    onPrimary = Color.White,
    primaryContainer = NebulaAccentContainer,
    onPrimaryContainer = NebulaAccentBright,
    secondary = NebulaAccentBright,
    onSecondary = NebulaBg,
    secondaryContainer = NebulaSurfaceInteractive,
    onSecondaryContainer = NebulaTextPrimary,
    background = NebulaBg,
    onBackground = NebulaTextPrimary,
    surface = NebulaSurface,
    onSurface = NebulaTextPrimary,
    surfaceVariant = NebulaSurfaceElevated,
    onSurfaceVariant = NebulaTextSecondary,
    surfaceContainerHigh = NebulaSurfaceElevated,
    surfaceContainerHighest = NebulaSurfaceInteractive,
    outline = NebulaBorder,
    outlineVariant = NebulaBorderSubtle,
    error = NebulaError,
    onError = Color.Black,
    errorContainer = Color(0xFF3E161E),
    onErrorContainer = NebulaError
)

@Composable
fun LitedirtTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = LitedirtDarkScheme,
        typography = LitedirtTypography,
        content = content
    )
}
