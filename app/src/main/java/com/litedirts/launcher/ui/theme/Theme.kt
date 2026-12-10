package com.litedirts.launcher.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LitedirtGlassScheme = lightColorScheme(
    primary = GlassAccent,
    onPrimary = Color.White,
    primaryContainer = GlassAccentSoft,
    onPrimaryContainer = GlassAccentDeep,
    secondary = GlassCyan,
    onSecondary = Color.White,
    secondaryContainer = GlassSurfaceTint,
    onSecondaryContainer = GlassTextPrimary,
    background = GlassBgMid,
    onBackground = GlassTextPrimary,
    surface = GlassSurfaceMid,
    onSurface = GlassTextPrimary,
    surfaceVariant = GlassSurfaceTint,
    onSurfaceVariant = GlassTextSecondary,
    outline = GlassBevelShadow,
    outlineVariant = GlassHighlightBright,
    error = GlassError,
    onError = Color.White
)

@Composable
fun LitedirtTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = true
            insetsController.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = LitedirtGlassScheme,
        typography = LitedirtTypography,
        content = content
    )
}
