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

@Composable
fun SettingsScreen(settings: UserSettings, onBack: () -> Unit, onActiveBrightnessChange: (Float) -> Unit, onRestBrightnessChange: (Float) -> Unit, onRestAfterMsChange: (Long) -> Unit, onNightModeChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(24.dp)) {
        Row(Modifier.fillMaxWidth().clickable { onBack() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("← CONFIGURAÇÕES", style = MaterialTheme.typography.titleLarge, color = PixelTextPrimary)
        }
        Spacer(Modifier.height(32.dp))
        RetroSlider("BRILHO ATIVO", "${(settings.activeBrightness * 100).toInt()}%", normalize(settings.activeBrightness, AppConfig.MIN_ACTIVE_BRIGHTNESS, AppConfig.MAX_ACTIVE_BRIGHTNESS), { onActiveBrightnessChange(denormalize(it, AppConfig.MIN_ACTIVE_BRIGHTNESS, AppConfig.MAX_ACTIVE_BRIGHTNESS)) })
        Spacer(Modifier.height(28.dp))
        RetroSlider("BRILHO REPOUSO", "${(settings.restBrightness * 100).toInt()}%", normalize(settings.restBrightness, AppConfig.MIN_REST_BRIGHTNESS, AppConfig.MAX_REST_BRIGHTNESS), { onRestBrightnessChange(denormalize(it, AppConfig.MIN_REST_BRIGHTNESS, AppConfig.MAX_REST_BRIGHTNESS)) })
        Spacer(Modifier.height(36.dp))
        SettingRow("TEMPO DE REPOUSO", formatRestDuration(settings.restAfterMs)) {
            val options = AppConfig.REST_DURATION_OPTIONS_MS
            val currentIndex = options.indexOf(settings.restAfterMs).let { if (it == -1) 1 else it }
            onRestAfterMsChange(options[(currentIndex + 1) % options.size])
        }
        Spacer(Modifier.height(20.dp))
        SettingRow("MODO NOTURNO", if (settings.nightModeEnabled) "LIGADO (22:00-07:00)" else "DESLIGADO") { onNightModeChange(!settings.nightModeEnabled) }
    }
}

@Composable
private fun SettingRow(label: String, value: String, onTap: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onTap() }.border(1.dp, PixelBorder).padding(vertical = 14.dp, horizontal = 16.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = PixelGreen)
    }
}

private fun normalize(value: Float, min: Float, max: Float) = ((value - min) / (max - min)).coerceIn(0f, 1f)
private fun denormalize(progress: Float, min: Float, max: Float) = (min + progress * (max - min)).coerceIn(min, max)
private fun formatRestDuration(ms: Long): String {
    val seconds = ms / 1000
    return when {
        seconds < 60 -> "$seconds segundos"
        seconds == 60L -> "1 minuto"
        seconds % 60 == 0L -> "${seconds / 60} minutos"
        else -> "$seconds segundos"
    }
}
