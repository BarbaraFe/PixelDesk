package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatTemperature

/**
 * Layout paisagem — pensado especificamente para a largura, não uma rotação do layout
 * retrato. Estrutura em duas linhas: [relógio/data] no topo, depois duas colunas
 * (clima | próximo compromisso) e, por fim, (agenda do dia | timer). A agenda completa
 * (lista de eventos, não só o destaque) só aparece aqui — no retrato ela continua sendo
 * uma tela separada, já que não há largura para mostrá-la junto.
 */
@Composable
fun LandscapeActiveContent(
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 16.dp)
    ) {
        // Linha 1: relógio + data (a engrenagem já é desenhada por cima, no Dashboard.kt).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(text = time, style = MaterialTheme.typography.titleLarge, color = PixelTextPrimary)
            Spacer(Modifier.width(16.dp))
            Text(
                text = dateLine,
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        HorizontalDivider()

        // Linha 2: clima | próximo compromisso.
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            LandscapeColumn(modifier = Modifier.weight(1f)) {
                WeatherSection(
                    weather = weather,
                    nowMillis = nowMillis,
                    onRefresh = onRefreshWeather,
                    onOpenSettings = onOpenSettings,
                    compact = true
                )
            }

            VerticalDivider()

            LandscapeColumn(modifier = Modifier.weight(1f)) {
                CalendarSection(
                    events = todayEvents,
                    calendarPermissionGranted = calendarPermissionGranted,
                    nowMillis = nowMillis,
                    onOpenAgenda = onOpenAgenda,
                    onOpenSettings = onOpenSettings
                )
            }
        }

        HorizontalDivider()

        // Linha 3: agenda do dia (lista compacta) | timer.
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            LandscapeColumn(modifier = Modifier.weight(1f), alignment = Alignment.Start) {
                CompactAgendaList(events = todayEvents, calendarPermissionGranted = calendarPermissionGranted)
            }

            VerticalDivider()

            LandscapeColumn(modifier = Modifier.weight(1f)) {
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
}

@Composable
fun LandscapeRestContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
    timer: DeskTimer,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    // No repouso, uma única faixa horizontal — bem mais discreta que o modo ativo.
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = time, style = MaterialTheme.typography.titleLarge, color = PixelTextPrimary)

        if (weather is WeatherUiState.Ready) {
            Text(
                text = "${formatTemperature(weather.data.temperature)} ${weather.data.condition.label}",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary
            )
        }

        if (calendarPermissionGranted) {
            val highlight = remember(todayEvents, nowMillis) {
                AgendaState.computeHighlight(todayEvents, nowMillis)
            }
            when (highlight) {
                is AgendaHighlight.NoEvents -> Text(
                    text = "AGENDA LIVRE",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )

                is AgendaHighlight.Upcoming -> Text(
                    text = "${highlight.event.title} EM ${AgendaState.formatRemainingShort(highlight.event.startTime - nowMillis)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )

                is AgendaHighlight.Ongoing -> Text(
                    text = "${highlight.event.title} EM ANDAMENTO",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )
            }
        }

        if (timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED) {
            TimerMiniLine(timer)
        }
    }
}

/** Lista compacta da agenda do dia, só com horário de início e título — sem detalhes. */
@Composable
private fun CompactAgendaList(events: List<CalendarEvent>, calendarPermissionGranted: Boolean) {
    if (!calendarPermissionGranted) return

    val timed = remember(events) { AgendaState.timedEventsSorted(events) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "AGENDA", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.height(10.dp))

        if (timed.isEmpty()) {
            Text(text = "SEM COMPROMISSOS", style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)
            return
        }

        timed.take(4).forEach { event ->
            Text(
                text = "${com.pixeldesk.clock.formatClockTime(event.startTime)}  ${event.title}",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
        if (timed.size > 4) {
            Text(
                text = "+ ${timed.size - 4} outros",
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }
    }
}

/** Coluna com padding lateral e alinhamento consistente entre os quatro quadrantes. */
@Composable
private fun LandscapeColumn(
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(16.dp),
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.Center
    ) {
        content()
    }
}

@Composable
private fun HorizontalDivider() {
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(PixelBorder)
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(1.dp)
            .background(PixelBorder)
    )
}
