package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pixeldesk.config.AppConfig
import com.pixeldesk.settings.UserSettings
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelGreen
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

/**
 * Tela de configurações da 0.2. Segue a mesma estética retrô do Dashboard: fundo escuro,
 * tipografia monospace, blocos e linhas finas — sem componentes Material 3 chamativos.
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    calendarPermissionGranted: Boolean,
    onBack: () -> Unit,
    onActiveBrightnessChange: (Float) -> Unit,
    onRestBrightnessChange: (Float) -> Unit,
    onRestAfterMsChange: (Long) -> Unit,
    onNightModeChange: (Boolean) -> Unit,
    onRequestCalendarPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = "← CONFIGURAÇÕES",
                style = MaterialTheme.typography.titleLarge,
                color = PixelTextPrimary
            )
        }

        Spacer(Modifier.height(32.dp))

        RetroSlider(
            label = "BRILHO ATIVO",
            valuePercentText = "${(settings.activeBrightness * 100).toInt()}%",
            progress = normalize(
                settings.activeBrightness,
                AppConfig.MIN_ACTIVE_BRIGHTNESS,
                AppConfig.MAX_ACTIVE_BRIGHTNESS
            ),
            onProgressChange = { progress ->
                onActiveBrightnessChange(
                    denormalize(progress, AppConfig.MIN_ACTIVE_BRIGHTNESS, AppConfig.MAX_ACTIVE_BRIGHTNESS)
                )
            }
        )

        Spacer(Modifier.height(28.dp))

        RetroSlider(
            label = "BRILHO REPOUSO",
            valuePercentText = "${(settings.restBrightness * 100).toInt()}%",
            progress = normalize(
                settings.restBrightness,
                AppConfig.MIN_REST_BRIGHTNESS,
                AppConfig.MAX_REST_BRIGHTNESS
            ),
            onProgressChange = { progress ->
                onRestBrightnessChange(
                    denormalize(progress, AppConfig.MIN_REST_BRIGHTNESS, AppConfig.MAX_REST_BRIGHTNESS)
                )
            }
        )

        Spacer(Modifier.height(36.dp))

        SettingRow(
            label = "TEMPO DE REPOUSO",
            value = formatRestDuration(settings.restAfterMs),
            onTap = {
                val options = AppConfig.REST_DURATION_OPTIONS_MS
                val currentIndex = options.indexOf(settings.restAfterMs).let { if (it == -1) 1 else it }
                val nextIndex = (currentIndex + 1) % options.size
                onRestAfterMsChange(options[nextIndex])
            }
        )

        Spacer(Modifier.height(20.dp))

        SettingRow(
            label = "MODO NOTURNO",
            value = if (settings.nightModeEnabled) "LIGADO (22:00–07:00)" else "DESLIGADO",
            onTap = { onNightModeChange(!settings.nightModeEnabled) }
        )

        Spacer(Modifier.height(36.dp))

        Text(
            text = "CALENDÁRIO",
            style = MaterialTheme.typography.labelSmall,
            color = PixelTextSecondary
        )

        Spacer(Modifier.height(8.dp))

        SettingRow(
            label = "ACESSO",
            value = if (calendarPermissionGranted) "PERMITIDO" else "NÃO AUTORIZADO — TOQUE PARA PEDIR",
            onTap = { if (!calendarPermissionGranted) onRequestCalendarPermission() }
        )

        Spacer(Modifier.height(20.dp))

        // Preparado para a 0.4+: por enquanto o PixelDesk sempre considera todos os
        // calendários visíveis do aparelho (requisito 15/21) — sem seleção nesta versão.
        SettingRow(
            label = "CALENDÁRIOS",
            value = "TODOS",
            onTap = {}
        )
    }
}

/** Linha de configuração "de opção única", que avança ao ser tocada — sem menus ou diálogos. */
@Composable
private fun SettingRow(label: String, value: String, onTap: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() }
            .border(width = 1.dp, color = PixelBorder)
            .padding(vertical = 14.dp, horizontal = 16.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(text = value, style = MaterialTheme.typography.bodyLarge, color = PixelGreen)
    }
}

private fun normalize(value: Float, min: Float, max: Float): Float =
    ((value - min) / (max - min)).coerceIn(0f, 1f)

private fun denormalize(progress: Float, min: Float, max: Float): Float =
    (min + progress * (max - min)).coerceIn(min, max)

private fun formatRestDuration(ms: Long): String {
    val seconds = ms / 1000
    return when {
        seconds < 60 -> "$seconds segundos"
        seconds == 60L -> "1 minuto"
        seconds % 60 == 0L -> "${seconds / 60} minutos"
        else -> "$seconds segundos"
    }
}
