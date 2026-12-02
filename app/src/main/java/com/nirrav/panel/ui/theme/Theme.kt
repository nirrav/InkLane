package com.nirrav.panel.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val PanelDarkColorScheme = darkColorScheme(
    primary = PanelAccent,
    onPrimary = PanelOnAccent,
    primaryContainer = PanelAccentContainer,
    onPrimaryContainer = PanelOnAccentContainer,
    secondary = PanelAccent,
    onSecondary = PanelOnAccent,
    secondaryContainer = PanelSurfaceHighlight,
    onSecondaryContainer = PanelTextPrimary,
    background = PanelBackground,
    onBackground = PanelTextPrimary,
    surface = PanelSurface,
    onSurface = PanelTextPrimary,
    surfaceVariant = PanelSurfaceElevated,
    onSurfaceVariant = PanelTextSecondary,
    surfaceContainerLow = PanelSurface,
    surfaceContainer = PanelSurfaceElevated,
    surfaceContainerHigh = PanelSurfaceHighlight,
    outline = PanelBorder,
    outlineVariant = PanelSurfaceHighlight,
    error = PanelError,
    onError = PanelOnAccent
)

@Composable
fun PanelTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = PanelBackground.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = PanelSurface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = PanelDarkColorScheme,
        typography = Typography,
        content = content
    )
}
