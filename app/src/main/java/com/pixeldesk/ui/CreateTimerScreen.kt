package com.pixeldesk.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.pixeldesk.config.AppConfig
import com.pixeldesk.ui.theme.PixelAmber
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.ui.theme.PixelTextTertiary

/**
 * Tela de criação/definição do timer.
 *
 * Fluxo (0.5 FIX): a usuária ajusta HORAS, MINUTOS e SEGUNDOS separadamente com [−]/[+],
 * e só quando toca em APLICAR o timer de fato começa a rodar — antes disso, ajustar os
 * valores aqui não muda nada no timer real (o estado só existe localmente nesta tela).
 *
 * Redesign visual: nada de caixas com borda ao redor de cada número — os controles são
 * texto puro com uma linha fina embaixo, no espírito "sistema", não "app com cards".
 *
 * Correção (0.5.1 FIX 2): em paisagem a tela tem pouca altura disponível; os espaçamentos
 * fixos empurravam o APLICAR para fora da área visível (sem rolagem, ficava inacessível).
 * Agora: (a) toda a tela tem rolagem como rede de segurança em qualquer orientação, e
 * (b) em paisagem os steppers e o APLICAR ficam lado a lado, numa composição pensada
 * para a largura em vez de empilhada na vertical.
 */
@Composable
fun CreateTimerScreen(
    onBack: () -> Unit,
    onApply: (durationMillis: Long) -> Unit
) {
    var hours by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_HOURS) }
    var minutes by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_MINUTES) }
    var seconds by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_SECONDS) }

    val totalMillis = (hours * 3_600L + minutes * 60L + seconds) * 1_000L
    val canApply = totalMillis > 0L
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = "← DEFINIR TIMER",
                style = MaterialTheme.typography.titleLarge,
                color = PixelTextPrimary
            )
        }

        if (isLandscape) {
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Steppers(hours, minutes, seconds, { hours = it }, { minutes = it }, { seconds = it })
                Spacer(Modifier.width(32.dp))
                ApplyAction(canApply = canApply, onClick = { onApply(totalMillis) })
            }
        } else {
            Spacer(Modifier.height(40.dp))
            Steppers(hours, minutes, seconds, { hours = it }, { minutes = it }, { seconds = it })
            Spacer(Modifier.height(40.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ApplyAction(canApply = canApply, onClick = { onApply(totalMillis) })
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Steppers(
    hours: Int,
    minutes: Int,
    seconds: Int,
    onHoursChange: (Int) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onSecondsChange: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        TimeStepper(
            label = "HORAS",
            value = hours,
            onDecrement = { onHoursChange((hours - 1).coerceAtLeast(0)) },
            onIncrement = { onHoursChange((hours + 1).coerceAtMost(AppConfig.MAX_TIMER_HOURS)) }
        )
        TimeStepper(
            label = "MINUTOS",
            value = minutes,
            onDecrement = { onMinutesChange((minutes - 1).coerceAtLeast(0)) },
            onIncrement = { onMinutesChange((minutes + 1).coerceAtMost(AppConfig.MAX_TIMER_MINUTES_OR_SECONDS)) }
        )
        TimeStepper(
            label = "SEGUNDOS",
            value = seconds,
            onDecrement = { onSecondsChange((seconds - 1).coerceAtLeast(0)) },
            onIncrement = { onSecondsChange((seconds + 1).coerceAtMost(AppConfig.MAX_TIMER_MINUTES_OR_SECONDS)) }
        )
    }
}

@Composable
private fun ApplyAction(canApply: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "APLICAR",
            style = MaterialTheme.typography.titleLarge,
            color = if (canApply) PixelAmber else PixelTextTertiary,
            modifier = Modifier
                .clickable(enabled = canApply) { onClick() }
                .padding(horizontal = 32.dp, vertical = 10.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (canApply) PixelAmber else PixelTextTertiary)
        )
    }
}

@Composable
private fun TimeStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)

        Spacer(Modifier.height(12.dp))

        Text(
            text = "−",
            style = MaterialTheme.typography.titleLarge,
            color = PixelTextSecondary,
            modifier = Modifier
                .clickable { onDecrement() }
                .padding(vertical = 6.dp, horizontal = 12.dp)
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "%02d".format(value),
            style = MaterialTheme.typography.displayMedium,
            color = PixelTextPrimary
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "+",
            style = MaterialTheme.typography.titleLarge,
            color = PixelTextSecondary,
            modifier = Modifier
                .clickable { onIncrement() }
                .padding(vertical = 6.dp, horizontal = 12.dp)
        )
    }
}
