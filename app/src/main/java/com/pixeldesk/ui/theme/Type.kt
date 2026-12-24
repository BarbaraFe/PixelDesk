package com.pixeldesk.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Fonte monospace nativa do Android, usada em quase todo o app (textos longos, rótulos,
 * corpo) — deliberadamente NÃO pixelada, para manter legibilidade (requisito da 0.6 FIX:
 * "TEXTOS LONGOS → fonte altamente legível").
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
        letterSpacing = 1.sp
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
        letterSpacing = 1.sp
    )
)

