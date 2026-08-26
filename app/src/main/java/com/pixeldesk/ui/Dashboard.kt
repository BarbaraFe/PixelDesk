package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pixeldesk.clock.rememberClock
import com.pixeldesk.config.AppConfig
import com.pixeldesk.state.DeviceState
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

/**
 * Tela única do PixelDesk 0.1: relógio + status, com duas variantes visuais
 * (ATIVO / REPOUSO) controladas de fora por [state].
 *
 * Qualquer toque na tela dispara [onInteraction], que é quem decide (na camada de
 * estado, fora daqui) se isso deve acordar o dispositivo.
 */
@Composable
fun Dashboard(
    state: DeviceState,
    brightnessPercent: Int,
    onInteraction: () -> Unit
) {
    val clock by rememberClock()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onInteraction() })
            }
    ) {
        ScreenTexture(modifier = Modifier.fillMaxSize())

        when (state) {
            DeviceState.ATIVO -> ActiveContent(
                time = clock.time,
                dateLine = clock.dateLine,
                brightnessPercent = brightnessPercent,
                modifier = Modifier.align(Alignment.Center)
            )

            DeviceState.REPOUSO -> RestContent(
                time = clock.time,
                dateLine = clock.dateLine,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun ActiveContent(
    time: String,
    dateLine: String,
    brightnessPercent: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.displayLarge,
            color = PixelTextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = dateLine,
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = AppConfig.APP_NAME,
            style = MaterialTheme.typography.titleLarge,
            color = PixelTextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        StatusLine(text = "● ATIVO")
        StatusLine(text = "BRILHO $brightnessPercent%")

        Spacer(modifier = Modifier.height(48.dp))

        Box(
            modifier = Modifier
                .border(width = 1.dp, color = PixelBorder)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = "TOQUE PARA INTERAGIR",
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }
    }
}

@Composable
private fun RestContent(
    time: String,
    dateLine: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.displayLarge,
            color = PixelTextPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            // No repouso a interface fica ainda mais minimalista: mostramos só
            // "SEG • 24 AGO", sem o ano, para reduzir a quantidade de informação na tela.
            text = dateLine.substringBeforeLast(" •"),
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )
    }
}

@Composable
private fun StatusLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = PixelTextSecondary,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}

/**
 * Textura extremamente sutil de linhas horizontais, lembrando a matriz de pixels de um
 * display antigo. O Canvas é redesenhado apenas quando o tamanho da tela muda (não há
 * animação nem loop), então o custo de GPU/bateria é desprezível — atende ao requisito
 * de que o efeito não pode pesar no dispositivo.
 */
@Composable
private fun ScreenTexture(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val lineSpacing = 4.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = PixelBorder.copy(alpha = 0.06f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
                cap = StrokeCap.Butt
            )
            y += lineSpacing
        }
    }
}
