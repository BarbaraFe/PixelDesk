package com.pixeldesk.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pixeldesk.calendar.AgendaHighlight
import com.pixeldesk.calendar.AgendaState
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.timer.DeskTimer
import com.pixeldesk.timer.TimerStatus
import com.pixeldesk.ui.theme.ClockTextStyle
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatTemperature

/**
 * Layout retrato — relógio, data, agenda, clima, timer (preservados da 0.4/0.5) e agora
 * mídia (0.6). Hierarquia quando há mídia ativa: relógio > mídia (capa/título/artista/
 * controles) > compromisso > timer > clima — as demais informações continuam visíveis,
 * só ficam abaixo (requisito: "não esconder completamente as outras informações"). Como
 * isso deixa a tela mais alta que a viewport em telas pequenas, a coluna vira rolável só
 * quando há mídia — sem mídia, o comportamento é idêntico ao da 0.5 (sem rolagem).
 */
@Composable
fun PortraitActiveContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
    timer: DeskTimer,
    media: MediaPlaybackState,
    nowMillis: Long,
    onOpenAgenda: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
    onCreateTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onRestartTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onOpenMediaSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timerActive = timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED
    val scrollModifier = if (media.hasVisibleContent) Modifier.verticalScroll(rememberScrollState()) else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(scrollModifier)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = time, style = ClockTextStyle, color = PixelTextPrimary)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = dateLine, style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)

        // Prioridade 2 quando há mídia: capa, título, artista, progresso, controles.
        if (media.hasVisibleContent) {
            DashboardDivider()
            MediaSection(
                media = media,
                nowMillis = nowMillis,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrevious = onMediaPrevious,
                onOpenSource = onOpenMediaSource
            )
        }

        DashboardDivider()

        // Próximo compromisso.
        CalendarSection(
            events = todayEvents,
            calendarPermissionGranted = calendarPermissionGranted,
            nowMillis = nowMillis,
            onOpenAgenda = onOpenAgenda,
            onOpenSettings = onOpenSettings
        )

        // Timer, só quando ativo (fica entre compromisso e clima).
        if (timerActive) {
            DashboardDivider()
            TimerSection(
                timer = timer,
                onCreateTimer = onCreateTimer,
                onPause = onPauseTimer,
                onResume = onResumeTimer,
                onRestart = onRestartTimer,
                onCancel = onCancelTimer
            )
        }

        DashboardDivider()

        // Clima.
        WeatherSection(
            weather = weather,
            nowMillis = nowMillis,
            onRefresh = onRefreshWeather,
            onOpenSettings = onOpenSettings
        )

        // Sem timer ativo: botão discreto de criação, sem o peso visual de um divisor cheio.
        if (!timerActive) {
            Spacer(Modifier.height(24.dp))
            TimerSection(
                timer = timer,
                onCreateTimer = onCreateTimer,
                onPause = onPauseTimer,
                onResume = onResumeTimer,
                onRestart = onRestartTimer,
                onCancel = onCancelTimer
            )
        }

        // Espaço extra no final quando rolável, para o último elemento não ficar colado
        // na borda da tela.
        if (media.hasVisibleContent) {
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun PortraitRestContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
    timer: DeskTimer,
    media: MediaPlaybackState,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = time, style = ClockTextStyle, color = PixelTextPrimary)

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            // No repouso a interface fica ainda mais minimalista: mostramos só
            // "SEG • 24 AGO", sem o ano, para reduzir a quantidade de informação na tela.
            text = dateLine.substringBeforeLast(" •"),
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )

        // Mídia reduzida no repouso (capa pequena + título/artista + posição), quando ativa.
        if (media.isAvailable) {
            Spacer(modifier = Modifier.height(18.dp))
            MediaSection(
                media = media,
                nowMillis = nowMillis,
                onPlayPause = {},
                onNext = {},
                onPrevious = {},
                onOpenSource = {},
                compact = true
            )
        }

        // Clima reduzido no repouso: só temperatura + condição, sem "atualizado".
        if (weather is WeatherUiState.Ready) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = formatTemperature(weather.data.temperature),
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary
            )
            Text(
                text = weather.data.condition.label,
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }

        // Resumo mínimo de agenda no repouso — só quando o calendário está disponível.
        if (calendarPermissionGranted) {
            val highlight = remember(todayEvents, nowMillis) {
                AgendaState.computeHighlight(todayEvents, nowMillis)
            }

            Spacer(modifier = Modifier.height(20.dp))

            when (highlight) {
                is AgendaHighlight.NoEvents -> {
                    Text(text = "AGENDA LIVRE", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
                }

                is AgendaHighlight.Upcoming -> {
                    Text(
                        text = highlight.event.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PixelTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "EM ${AgendaState.formatRemainingShort(highlight.event.startTime - nowMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelTextSecondary
                    )
                }

                is AgendaHighlight.Ongoing -> {
                    Text(
                        text = highlight.event.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PixelTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(text = "EM ANDAMENTO", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
                }
            }
        }

        // Timer, ainda rodando/pausado — continua atualizando também em repouso.
        if (timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED) {
            Spacer(modifier = Modifier.height(20.dp))
            TimerMiniLine(timer)
        }
    }
}
