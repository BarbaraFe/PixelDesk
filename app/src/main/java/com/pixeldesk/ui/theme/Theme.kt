package com.pixeldesk.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

internal val LightPanel = staticCompositionLocalOf { false }

@Composable
fun PixelDeskTheme(light: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LightPanel provides light) {
        val scheme = if (light) lightColorScheme() else darkColorScheme()
        MaterialTheme(
            colorScheme = scheme.copy(
                background = PixelBackground, surface = PixelBackground,
                primary = PixelAmber, secondary = PixelTextSecondary,
                onBackground = PixelTextPrimary, onSurface = PixelTextPrimary,
                error = PixelRed, onPrimary = if (light) Color.White else Color.Black
            ), typography = PixelTypography, content = content
        )
    }
}
