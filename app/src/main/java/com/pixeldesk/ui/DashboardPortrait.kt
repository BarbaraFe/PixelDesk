package com.pixeldesk.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.pixeldesk.timer.DeskTimer
import com.pixeldesk.timer.TimerStatus
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatTemperature

/**
 * Layout retrato — praticamente idêntico ao da 0.4 (relógio, data, agenda, clima),
 * preservado como estava. A única novidade é o timer: quando ativo, ganha destaque logo
 * após o compromisso (prioridade 3, antes do clima); quando ocioso, aparece só como um
 * botão discreto "DEFINIR TIMER" ao final.
 */
@Composable
fun PortraitActiveContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
    timer: DeskTimer,
    nowMillis: Long,
    onOpenAgenda: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
    onCreateTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onRestartTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timerActive = timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = time, style = MaterialTheme.typography.displayLarge, color = PixelTextPrimary)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = dateLine, style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)

        DashboardDivider()

        // Prioridade 2: próximo compromisso.
        CalendarSection(
            events = todayEvents,
            calendarPermissionGranted = calendarPermissionGranted,
            nowMillis = nowMillis,
            onOpenAgenda = onOpenAgenda,
            onOpenSettings = onOpenSettings
        )

        // Prioridade 3: timer, só quando ativo (fica entre compromisso e clima).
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

        // Prioridade 3 (sem timer) / 4 (com timer): clima.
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
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = time, style = MaterialTheme.typography.displayLarge, color = PixelTextPrimary)

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            // No repouso a interface fica ainda mais minimalista: mostramos só
            // "SEG • 24 AGO", sem o ano, para reduzir a quantidade de informação na tela.
            text = dateLine.substringBeforeLast(" •"),
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )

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
