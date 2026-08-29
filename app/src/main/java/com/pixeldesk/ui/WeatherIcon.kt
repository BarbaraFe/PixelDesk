package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.pixeldesk.ui.theme.PixelBlue
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.ui.theme.PixelYellow
import com.pixeldesk.weather.WeatherCondition

private const val GRID = 8

// Cada padrão é uma grade 8x8: '1' = pixel aceso, '0' = apagado. Desenhados à mão para
// parecer ícones de display antigo, não ilustrações modernas (requisito 9).
private val PATTERNS: Map<WeatherCondition, List<String>> = mapOf(
    WeatherCondition.CLEAR to listOf(
        "00100100",
        "00011000",
        "01111110",
        "11111111",
        "11111111",
        "01111110",
        "00011000",
        "00100100"
    ),
    WeatherCondition.PARTLY_CLOUDY to listOf(
        "00110000",
        "01111000",
        "00110000",
        "00111100",
        "01111110",
        "11111111",
        "11111110",
        "00000000"
    ),
    WeatherCondition.CLOUDY to listOf(
        "00000000",
        "00111000",
        "01111100",
        "11111110",
        "11111111",
        "01111110",
        "00000000",
        "00000000"
    ),
    WeatherCondition.FOG to listOf(
        "00000000",
        "01111100",
        "00000000",
        "11111110",
        "00000000",
        "01111100",
        "00000000",
        "11111110"
    ),
    WeatherCondition.DRIZZLE to listOf(
        "00111000",
        "01111100",
        "11111110",
        "01111100",
        "00000000",
        "01010100",
        "00101000",
        "01010100"
    ),
    WeatherCondition.RAIN to listOf(
        "00111000",
        "01111100",
        "11111110",
        "01111100",
        "01010100",
        "10101010",
        "01010100",
        "10101010"
    ),
    WeatherCondition.SNOW to listOf(
        "00111000",
        "01111100",
        "11111110",
        "01111100",
        "00000000",
        "01010100",
        "00000000",
        "01010100"
    ),
    WeatherCondition.THUNDERSTORM to listOf(
        "00111000",
        "01111100",
        "11111110",
        "01111100",
        "00010000",
        "00111000",
        "00010000",
        "00100000"
    ),
    WeatherCondition.UNKNOWN to listOf(
        "00000000",
        "00111100",
        "01000010",
        "00000100",
        "00001000",
        "00000000",
        "00001000",
        "00000000"
    )
)

/**
 * Desenha o ícone de clima como uma grade 8x8 de blocos — mesmo princípio (e mesmo
 * custo, desprezível) do ScreenTexture já usado no Dashboard: um Canvas estático, sem
 * animação, sem bibliotecas de ícones, sem assets externos.
 */
@Composable
fun WeatherIcon(condition: WeatherCondition, modifier: Modifier = Modifier) {
    val pattern = PATTERNS[condition] ?: PATTERNS.getValue(WeatherCondition.UNKNOWN)
    val color = when (condition) {
        WeatherCondition.CLEAR -> PixelYellow
        WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.THUNDERSTORM -> PixelBlue
        else -> PixelTextSecondary
    }

    Canvas(modifier = modifier) {
        val cell = size.width / GRID
        pattern.forEachIndexed { row, line ->
            line.forEachIndexed { col, char ->
                if (char == '1') {
                    drawRect(
                        color = color,
                        topLeft = Offset(col * cell, row * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}
