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
    onStart: (minutes: Int) -> Unit
) {
    var minutes by remember { mutableIntStateOf(AppConfig.DEFAULT_TIMER_MINUTES) }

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

        Spacer(Modifier.height(40.dp))

        Text(
            text = "MINUTOS",
            style = MaterialTheme.typography.labelSmall,
            color = PixelTextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepButton(symbol = "−") {
                minutes = (minutes - 5).coerceAtLeast(AppConfig.MIN_TIMER_MINUTES)
            }

            Text(
                text = "$minutes",
                style = MaterialTheme.typography.displayLarge,
                color = PixelTextPrimary,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .wrapContentWidth(Alignment.CenterHorizontally)
            )

            StepButton(symbol = "+") {
                minutes = (minutes + 5).coerceAtMost(AppConfig.MAX_TIMER_MINUTES)
            }
        }

        Spacer(Modifier.height(40.dp))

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
            items(AppConfig.TIMER_QUICK_PRESETS_MINUTES) { preset ->
                PresetChip(
                    minutes = preset,
                    selected = preset == minutes,
                    onClick = { minutes = preset }
                )
            }
        }

        Spacer(Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .border(width = 1.dp, color = PixelGreen)
                .clickable { onStart(minutes) }
                .padding(horizontal = 40.dp, vertical = 14.dp)
        ) {
            Text(text = "INICIAR", style = MaterialTheme.typography.bodyLarge, color = PixelGreen)
        }
    }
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
private fun PresetChip(minutes: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = if (selected) PixelGreen else PixelBorder)
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$minutes",
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) PixelGreen else PixelTextSecondary
        )
    }
}
