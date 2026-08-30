package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pixeldesk.config.AppConfig
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelGreen
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

/**
 * Tela de criação de timer (requisito: sem teclado numérico complexo). A usuária ajusta
 * os minutos com os botões −/+ ou toca direto em um dos presets rápidos, depois confirma
 * em INICIAR.
 */
@Composable
fun CreateTimerScreen(
    onBack: () -> Unit,
    onApply: (durationMs: Long) -> Unit
) {
    var hours by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_HOURS) }
    var minutes by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_MINUTES) }
    var seconds by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_SECONDS) }

    fun totalMs(): Long = ((hours * 3600L + minutes * 60L + seconds) * 1000L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = "← CRIAR TIMER",
                style = MaterialTheme.typography.titleLarge,
                color = PixelTextPrimary
            )
        }

        Spacer(Modifier.height(32.dp))

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TimeField(label = "HORAS", value = hours, onChange = {
                hours = it.coerceIn(AppConfig.MIN_TIMER_HOURS, AppConfig.MAX_TIMER_HOURS)
            })
            TimeField(label = "MINUTOS", value = minutes, onChange = {
                minutes = it.coerceIn(AppConfig.MIN_TIMER_MINUTES, AppConfig.MAX_TIMER_MINUTES)
            })
            TimeField(label = "SEGUNDOS", value = seconds, onChange = {
                seconds = it.coerceIn(AppConfig.MIN_TIMER_SECONDS, AppConfig.MAX_TIMER_SECONDS)
            })
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = "SELEÇÃO RÁPIDA",
            style = MaterialTheme.typography.labelSmall,
            color = PixelTextSecondary
        )

        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.height(160.dp)
        ) {
            items(AppConfig.TIMER_QUICK_PRESETS_MS) { presetMs ->
                val presetHours = (presetMs / 3_600_000L).toInt()
                val presetMinutes = ((presetMs % 3_600_000L) / 60_000L).toInt()
                val presetSeconds = ((presetMs % 60_000L) / 1000L).toInt()
                val selected = totalMs() == presetMs
                PresetChip(
                    label = formatPresetLabel(presetHours, presetMinutes, presetSeconds),
                    selected = selected,
                    onClick = {
                        hours = presetHours
                        minutes = presetMinutes
                        seconds = presetSeconds
                    }
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .border(width = 1.dp, color = PixelGreen)
                .clickable { onApply(totalMs()) }
                .padding(horizontal = 40.dp, vertical = 14.dp)
        ) {
            Text(text = "APLICAR", style = MaterialTheme.typography.bodyLarge, color = PixelGreen)
        }
    }
}

@Composable
private fun TimeField(label: String, value: Int, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(symbol = "−") { onChange(value - 1) }
            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleLarge,
                color = PixelTextPrimary,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .wrapContentWidth(Alignment.CenterHorizontally)
            )
            StepButton(symbol = "+") { onChange(value + 1) }
        }
    }
}

private fun formatPresetLabel(hours: Int, minutes: Int, seconds: Int): String {
    val parts = buildList {
        if (hours > 0) add("${hours}h")
        if (minutes > 0 || hours > 0) add("${minutes}m")
        if (seconds > 0 || (hours == 0 && minutes == 0)) add("${seconds}s")
    }
    return if (parts.isEmpty()) "0s" else parts.joinToString(" ")
}


@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .border(width = 1.dp, color = PixelBorder)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(text = symbol, style = MaterialTheme.typography.titleLarge, color = PixelTextPrimary)
    }
}

@Composable
private fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = if (selected) PixelGreen else PixelBorder)
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) PixelGreen else PixelTextSecondary
        )
    }
}
