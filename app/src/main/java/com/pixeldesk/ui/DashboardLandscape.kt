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
import androidx.compose.foundation.layout.widthIn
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
import com.pixeldesk.ui.theme.PixelBorder
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatTemperature

@Composable
fun LandscapeActiveContent(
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
    Row(modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            PixelClock(time, Modifier.widthIn(max = 236.dp))
            Spacer(Modifier.height(8.dp))
            Text(dateLine, color = PixelTextSecondary, style = MaterialTheme.typography.bodyLarge)
            if (media.hasVisibleContent) {
                DashboardDivider()
                MediaSection(media, nowMillis, onMediaPlayPause, onMediaNext, onMediaPrevious,
                    onOpenMediaSource, artworkSize = 48.dp)
            }
            DashboardDivider()
            WeatherSection(weather, nowMillis, onRefreshWeather, onOpenSettings, compact = true)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            CalendarSection(todayEvents, calendarPermissionGranted, nowMillis, onOpenAgenda, onOpenSettings)
            DashboardDivider()
            PlannerSection(nowMillis)
            DashboardDivider()
            TimerSection(timer, onCreateTimer, onPauseTimer, onResumeTimer, onRestartTimer, onCancelTimer)
            DashboardDivider()
            CompactAgendaList(todayEvents, calendarPermissionGranted)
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
    media: MediaPlaybackState,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    // No repouso, uma única faixa horizontal — bem mais discreta que o modo ativo.
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixelClock(time, Modifier.weight(1f))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {

            if (media.isAvailable) {
                MediaMiniLine(media = media, nowMillis = nowMillis)
            }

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
