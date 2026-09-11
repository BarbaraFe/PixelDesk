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

/**
 * Fonte pixelada de verdade para o relógio (0.6 FIX) — este é o ÚNICO lugar do projeto
 * que precisa mudar para ativá-la.
 *
 * IMPORTANTE — leia antes de compilar: este ambiente de desenvolvimento não tem acesso
 * à internet, então não foi possível baixar o arquivo binário de uma fonte real aqui.
 * `ClockFontFamily` está com `FontFamily.Monospace` por padrão para o projeto continuar
 * compilando exatamente como está. Para ativar a fonte pixelada de verdade:
 *
 * 1. Baixe uma fonte pixel open source (licença OFL). Recomendação: "Press Start 2P",
 *    disponível em https://fonts.google.com/specimen/Press+Start+2P (procure o botão
 *    "Download family" na página — arquivo .ttf, licença SIL Open Font License).
 * 2. Copie o arquivo .ttf para `app/src/main/res/font/press_start_2p.ttf`
 *    (nome do arquivo em minúsculas, só letras/números/underscore — regra do Android).
 * 3. Descomente as duas linhas abaixo e apague a linha "val ClockFontFamily = PixelFontFamily".
 *
 * ```
 * // import androidx.compose.ui.text.font.Font
 * // import com.pixeldesk.R
 * // val ClockFontFamily = FontFamily(Font(R.font.press_start_2p))
 * ```
 *
 * Nenhum outro arquivo precisa mudar — os textos de relógio já usam `ClockTextStyle`/
 * `ClockTextStyleCompact` diretamente, não a tipografia genérica do tema.
 */
val ClockFontFamily: FontFamily = PixelFontFamily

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

/**
 * Estilo específico do relógio — usa [ClockFontFamily] diretamente (não
 * `MaterialTheme.typography.displayLarge`), exatamente para não depender só do Theme
 * (requisito explícito da 0.6 FIX: "Aplicar explicitamente no componente do relógio.
 * Não depender apenas do Theme.").
 */
val ClockTextStyle = TextStyle(
    fontFamily = ClockFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 88.sp,
    letterSpacing = 1.sp
)

/** Mesma ideia de [ClockTextStyle], em tamanho menor — usado no relógio do layout paisagem. */
val ClockTextStyleCompact = TextStyle(
    fontFamily = ClockFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    letterSpacing = 1.sp
)
