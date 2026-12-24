package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.size
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.clock.rememberClock
import com.pixeldesk.clock.rememberNowMillis
import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.state.DeviceState
import com.pixeldesk.timer.DeskTimer
import com.pixeldesk.timer.TimerStatus
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.weather.WeatherUiState

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.pixeldesk.ui.theme.*

@Composable
fun Dashboard(
    state: DeviceState,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
    timer: DeskTimer,
    media: MediaPlaybackState,
    onInteraction: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAgenda: () -> Unit,
    onRefreshWeather: () -> Unit,
    onCreateTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onRestartTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismissTimer: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onOpenMediaSource: () -> Unit,
    mascotEnabled: Boolean = true
) {
    val interact by rememberUpdatedState(onInteraction)
    val clock by rememberClock()
    val now by rememberNowMillis()
    val active = state == DeviceState.ATIVO
    PlannerDialog()
    BoxWithConstraints(Modifier.fillMaxSize().background(PixelBackground)
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                interact()
            }
        }) {
        val wide = maxWidth > maxHeight
        val density = LocalDensity.current
        val factor = if (wide) minOf(maxWidth / 600.dp, maxHeight / 302.dp)
            else minOf(maxWidth / 320.dp, maxHeight / 548.dp)
        CompositionLocalProvider(LocalDensity provides Density(
            density.density * factor.coerceIn(.55f, 1.15f), density.fontScale.coerceAtMost(1.15f))) {
            val face: @Composable () -> Unit = {
                ClockFace(clock.time, clock.dateLine, weather, active, onRefreshWeather, onOpenSettings)
            }
            val agenda: @Composable () -> Unit = {
                DeskAgenda(todayEvents, calendarPermissionGranted, now, active, onOpenAgenda, onOpenSettings)
            }
            val tasks: @Composable () -> Unit = { PlannerSection(now, active) }
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (mascotEnabled) {
                        SmilingBot(active, media.isPlaying)
                        Spacer(Modifier.width(8.dp))
                    }
                    if (!wide && timer.status in listOf(TimerStatus.RUNNING, TimerStatus.PAUSED)) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DeskText("PIXELDESK", Modifier.weight(1f), 12, PixelTextSecondary)
                    }
                    TimerStrip(timer, active, onCreateTimer, onPauseTimer, onResumeTimer, onRestartTimer, onCancelTimer)
                    if (active) Action("⚙", "Configurações", onOpenSettings)
                }
                Box(Modifier.weight(1f)) {
                    if (wide) LandscapePanel(face, agenda, tasks) else PortraitPanel(face, agenda, tasks)
                }
                if (media.hasVisibleContent) {
                    Rule()
                    MediaSection(media, now, onMediaPlayPause, onMediaNext, onMediaPrevious,
                        onOpenMediaSource, compact = !active, wide = wide)
                }
            }
            if (timer.status == TimerStatus.FINISHED) TimerFinishedOverlay(onDismissTimer)
        }
    }
}
