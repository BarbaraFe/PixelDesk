package com.pixeldesk.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Usa a fonte monospace nativa do Android para reforçar a estética de terminal/display
 * digital sem depender de arquivos de fonte externos (o que poderia complicar o build).
 *
 * Se no futuro uma fonte pixel dedicada (ex.: "Press Start 2P") for adicionada em
 * res/font/, basta trocar FontFamily.Monospace por essa fonte aqui — nenhum outro
 * arquivo precisa mudar.
 */
val PixelFontFamily = FontFamily.Monospace

val PixelTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PixelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 88.sp,
        letterSpacing = 1.sp
    ),
    // Segunda maior hierarquia: relógio em telas menores (paisagem) e a contagem do timer.
    displayMedium = TextStyle(
        fontFamily = PixelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        letterSpacing = 1.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PixelFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        letterSpacing = 4.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PixelFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 1.sp
    ),
    // Rótulos "de sistema" (PRÓXIMO, TIMER, CLIMA...): tracking largo, tudo maiúsculo —
    // é o que dá a sensação de dot-matrix/painel técnico, não de card de app comum.
    labelSmall = TextStyle(
        fontFamily = PixelFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        letterSpacing = 3.sp
    )
)
