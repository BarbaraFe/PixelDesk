package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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

/**
 * Tela principal do PixelDesk: relógio + data + agenda + clima + timer + mídia, com
 * layouts dedicados para retrato ([PortraitActiveContent]/[PortraitRestContent]) e
 * paisagem ([LandscapeActiveContent]/[LandscapeRestContent]) — este composable só decide
 * qual usar (via [LocalConfiguration]) e desenha o que é comum aos dois: a textura de
 * fundo, a engrenagem, a detecção de toque, e o overlay de "timer finalizado".
 *
 * Novidade da 0.6: mídia (Android MediaSession). Lógica de brilho, inatividade,
 * calendário, clima, timer e mídia continua fora daqui.
 */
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
    onOpenMediaSource: () -> Unit
) {
    val clock by rememberClock()
    val nowMillis by rememberNowMillis()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onInteraction() })
            }
    ) {
        ScreenTexture(modifier = Modifier.fillMaxSize())

        if (state == DeviceState.ATIVO) {
            Text(
                text = "⚙",
                style = MaterialTheme.typography.titleLarge,
                color = PixelTextSecondary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .clickable { onOpenSettings() }
            )
        }

        if (isLandscape) {
            when (state) {
                DeviceState.ATIVO -> LandscapeActiveContent(
                    time = clock.time,
                    dateLine = clock.dateLine,
                    todayEvents = todayEvents,
                    calendarPermissionGranted = calendarPermissionGranted,
                    weather = weather,
                    timer = timer,
                    media = media,
                    nowMillis = nowMillis,
                    onOpenAgenda = onOpenAgenda,
                    onOpenSettings = onOpenSettings,
                    onRefreshWeather = onRefreshWeather,
                    onCreateTimer = onCreateTimer,
                    onPauseTimer = onPauseTimer,
                    onResumeTimer = onResumeTimer,
                    onRestartTimer = onRestartTimer,
                    onCancelTimer = onCancelTimer,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious,
                    onOpenMediaSource = onOpenMediaSource,
                    modifier = Modifier.fillMaxSize()
                )

                DeviceState.REPOUSO -> LandscapeRestContent(
                    time = clock.time,
                    dateLine = clock.dateLine,
                    todayEvents = todayEvents,
                    calendarPermissionGranted = calendarPermissionGranted,
                    weather = weather,
                    timer = timer,
                    media = media,
                    nowMillis = nowMillis,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else {
            when (state) {
                DeviceState.ATIVO -> PortraitActiveContent(
                    time = clock.time,
                    dateLine = clock.dateLine,
                    todayEvents = todayEvents,
                    calendarPermissionGranted = calendarPermissionGranted,
                    weather = weather,
                    timer = timer,
                    media = media,
                    nowMillis = nowMillis,
                    onOpenAgenda = onOpenAgenda,
                    onOpenSettings = onOpenSettings,
                    onRefreshWeather = onRefreshWeather,
                    onCreateTimer = onCreateTimer,
                    onPauseTimer = onPauseTimer,
                    onResumeTimer = onResumeTimer,
                    onRestartTimer = onRestartTimer,
                    onCancelTimer = onCancelTimer,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious,
                    onOpenMediaSource = onOpenMediaSource,
                    modifier = Modifier.align(Alignment.Center)
                )

                DeviceState.REPOUSO -> PortraitRestContent(
                    time = clock.time,
                    dateLine = clock.dateLine,
                    todayEvents = todayEvents,
                    calendarPermissionGranted = calendarPermissionGranted,
                    weather = weather,
                    timer = timer,
                    media = media,
                    nowMillis = nowMillis,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Overlay de "timer finalizado": aparece por cima de qualquer layout/modo, e só
        // some quando a usuária tocar em DISPENSAR (nunca sozinho).
        if (timer.status == TimerStatus.FINISHED) {
            TimerFinishedOverlay(onDismiss = onDismissTimer)
        }
    }
}
