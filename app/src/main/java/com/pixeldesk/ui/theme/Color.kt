package com.pixeldesk.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PixelBackground: Color @Composable get() = if (LightPanel.current) Color.White else Color.Black
val PixelTextPrimary: Color @Composable get() = if (LightPanel.current) Color(0xFF161618) else Color(0xFFF4F4F0)
val PixelTextSecondary: Color @Composable get() = if (LightPanel.current) Color(0xFF55565A) else Color(0xFFB3B4B7)
val PixelAmber: Color @Composable get() = if (LightPanel.current) Color(0xFFB53B00) else Color(0xFFFF773D)
val PixelBorder: Color @Composable get() = if (LightPanel.current) Color(0xFFDADADD) else Color(0xFF333336)
val PixelGreen: Color @Composable get() = if (LightPanel.current) Color(0xFF406239) else Color(0xFFA4CD91)
val PixelYellow: Color @Composable get() = if (LightPanel.current) Color(0xFF835B00) else Color(0xFFFFD369)
val PixelBlue: Color @Composable get() = if (LightPanel.current) Color(0xFF296596) else Color(0xFF99CDEF)
val PixelRed: Color @Composable get() = if (LightPanel.current) Color(0xFFA02D33) else Color(0xFFFF928D)
val PixelTextTertiary: Color @Composable get() = PixelTextSecondary.copy(alpha = .65f)
