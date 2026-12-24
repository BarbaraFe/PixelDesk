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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pixeldesk.config.AppConfig
import com.pixeldesk.settings.OrientationMode
import com.pixeldesk.settings.UserSettings
import com.pixeldesk.spotify.SpotifyAuthState
import com.pixeldesk.spotify.SpotifyConfig
import androidx.compose.ui.platform.LocalContext
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelAmber
import com.pixeldesk.ui.theme.PixelRed
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

/**
 * Tela de configurações. Segue a mesma estética retrô do Dashboard: fundo escuro,
 * tipografia monospace, blocos e linhas finas — sem componentes Material 3 chamativos.
 *
 * 0.6 FIX: a seção MÍDIA (acesso a notificações) virou SPOTIFY (conectar/desconectar via
 * OAuth Authorization Code with PKCE) — a abordagem antiga foi removida por completo.
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    calendarPermissionGranted: Boolean,
    spotifyAuthState: SpotifyAuthState,
    onBack: () -> Unit,
    onActiveBrightnessChange: (Float) -> Unit,
    onRestBrightnessChange: (Float) -> Unit,
    onRestAfterMsChange: (Long) -> Unit,
    onNightModeChange: (Boolean) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onWeatherCityChange: (String) -> Unit,
    onWeatherUpdateIntervalChange: (Long) -> Unit,
    onOrientationModeChange: (OrientationMode) -> Unit,
    onConnectSpotify: () -> Unit,
    onDisconnectSpotify: () -> Unit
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

        SectionHeader("DISPLAY")

        Spacer(Modifier.height(16.dp))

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

        Spacer(Modifier.height(28.dp))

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

        SectionHeader("CLIMA")

        Spacer(Modifier.height(16.dp))

        WeatherCityField(
            currentCity = settings.weatherCity,
            onCommit = onWeatherCityChange
        )

        Spacer(Modifier.height(20.dp))

        SettingRow(
            label = "ATUALIZAÇÃO",
            value = formatWeatherInterval(settings.weatherUpdateIntervalMs),
            onTap = {
                val options = AppConfig.WEATHER_UPDATE_INTERVAL_OPTIONS_MS
                val currentIndex = options.indexOf(settings.weatherUpdateIntervalMs).let { if (it == -1) 1 else it }
                val nextIndex = (currentIndex + 1) % options.size
                onWeatherUpdateIntervalChange(options[nextIndex])
            }
        )

        Spacer(Modifier.height(36.dp))

        SectionHeader("CALENDÁRIO")

        Spacer(Modifier.height(16.dp))

        SettingRow(
            label = "ACESSO",
            value = if (calendarPermissionGranted) "PERMITIDO" else "NÃO AUTORIZADO — TOQUE PARA PEDIR",
            onTap = { if (!calendarPermissionGranted) onRequestCalendarPermission() }
        )

        Spacer(Modifier.height(20.dp))

        // Preparado para o futuro: por enquanto o PixelDesk sempre considera todos os
        // calendários visíveis do aparelho — sem seleção nesta versão.
        SettingRow(
            label = "CALENDÁRIOS",
            value = "TODOS",
            onTap = {}
        )

        Spacer(Modifier.height(36.dp))

        SectionHeader("ORIENTAÇÃO")

        Spacer(Modifier.height(16.dp))

        OrientationOption(
            label = "AUTOMÁTICA",
            selected = settings.orientationMode == OrientationMode.AUTO,
            onClick = { onOrientationModeChange(OrientationMode.AUTO) }
        )
        Spacer(Modifier.height(10.dp))
        OrientationOption(
            label = "VERTICAL",
            selected = settings.orientationMode == OrientationMode.PORTRAIT,
            onClick = { onOrientationModeChange(OrientationMode.PORTRAIT) }
        )
        Spacer(Modifier.height(10.dp))
        OrientationOption(
            label = "HORIZONTAL",
            selected = settings.orientationMode == OrientationMode.LANDSCAPE,
            onClick = { onOrientationModeChange(OrientationMode.LANDSCAPE) }
        )

        Spacer(Modifier.height(36.dp))

        SectionHeader("SPOTIFY")

        Spacer(Modifier.height(16.dp))

        if (SpotifyConfig.CLIENT_ID.isBlank() &&
            spotifyAuthState != SpotifyAuthState.CONNECTED &&
            spotifyAuthState != SpotifyAuthState.CONNECTING) {
            SpotifyClientField()
        }
        when (spotifyAuthState) {
            SpotifyAuthState.CONNECTED -> {
                SettingRow(label = "STATUS", value = "CONECTADO", onTap = {})
                Spacer(Modifier.height(10.dp))
                RetroTextAction(text = "DESCONECTAR", color = PixelRed, onClick = onDisconnectSpotify)
            }

            SpotifyAuthState.CONNECTING -> {
                SettingRow(label = "STATUS", value = "CONECTANDO...", onTap = {})
                RetroTextAction(text = "CANCELAR LOGIN", color = PixelAmber, onClick = onDisconnectSpotify)
            }

            SpotifyAuthState.TOKEN_EXPIRED -> {
                SettingRow(label = "STATUS", value = "SESSÃO EXPIRADA", onTap = {})
                Spacer(Modifier.height(10.dp))
                RetroTextAction(text = "CONECTAR SPOTIFY", color = PixelAmber, onClick = onConnectSpotify)
            }

            SpotifyAuthState.ERROR -> {
                SettingRow(label = "STATUS", value = "ERRO AO CONECTAR", onTap = {})
                Spacer(Modifier.height(10.dp))
                RetroTextAction(text = "TENTAR NOVAMENTE", color = PixelAmber, onClick = onConnectSpotify)
            }

            SpotifyAuthState.NOT_CONNECTED -> {
                SettingRow(label = "STATUS", value = "NÃO CONECTADO", onTap = {})
                Spacer(Modifier.height(10.dp))
                RetroTextAction(text = "CONECTAR SPOTIFY", color = PixelAmber, onClick = onConnectSpotify)
            }
        }
    }
}

@Composable
private fun OrientationOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = if (selected) "◉" else "○",
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) PixelAmber else PixelTextSecondary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) PixelAmber else PixelTextSecondary
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = PixelAmber
    )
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
        Text(text = value, style = MaterialTheme.typography.bodyLarge, color = PixelAmber)
    }
}

/**
 * Campo de texto para a cidade do clima. Digitar não salva a cada tecla (evitaria
 * geocodificar a cada letra); o valor só é aplicado ao confirmar no teclado ("concluído").
 */
@Composable
private fun WeatherCityField(currentCity: String, onCommit: (String) -> Unit) {
    var text by remember(currentCity) { mutableStateOf(currentCity) }
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "LOCAL", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = PixelTextPrimary),
            cursorBrush = SolidColor(PixelAmber),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                onCommit(text.trim())
                focusManager.clearFocus()
            }),
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = PixelBorder)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        )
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

private fun formatWeatherInterval(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        minutes < 60 -> "$minutes minutos"
        minutes == 60L -> "1 hora"
        minutes % 60 == 0L -> "${minutes / 60} horas"
        else -> "$minutes minutos"
    }
}

@Composable
private fun SpotifyClientField() {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var saved by remember { mutableStateOf(SpotifyConfig.clientId(context)) }
    var input by remember { mutableStateOf(saved) }
    Text("Use apenas o Client ID público do app no Spotify Developer Dashboard. Nunca cole o Client Secret.",
        color = PixelTextSecondary)
    androidx.compose.material3.OutlinedTextField(
        value = input, onValueChange = { input = it.trim() }, singleLine = true,
        label = { Text("Client ID do Spotify") },
        isError = input.isNotEmpty() && !SpotifyConfig.validId(input),
        modifier = Modifier.fillMaxWidth()
    )
    androidx.compose.material3.TextButton(
        enabled = input != saved && SpotifyConfig.validId(input),
        onClick = {
            SpotifyConfig.saveId(context, input)
            saved = input
            focus.clearFocus()
        }
    ) { Text(if (input == saved && saved.isNotBlank()) "ID salvo" else "Salvar ID") }
    Spacer(Modifier.height(8.dp))
}
