package com.pixeldesk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// O PixelDesk é sempre escuro por design (não segue o tema claro/escuro do sistema):
// isso faz parte da identidade de "display retrô" do produto.
private val PixelDeskColorScheme = darkColorScheme(
    background = PixelBackground,
    surface = PixelBackground,
    primary = PixelGreen,
    secondary = PixelTextSecondary,
    tertiary = PixelYellow,
    onBackground = PixelTextPrimary,
    onSurface = PixelTextPrimary,
    error = PixelRed
)

@Composable
fun PixelDeskTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelDeskColorScheme,
        typography = PixelTypography,
        content = content
    )
}
