package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pixeldesk.clock.rememberClock
import com.pixeldesk.calendar.AgendaHighlight
import com.pixeldesk.calendar.AgendaState
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.config.AppConfig
import com.pixeldesk.state.DeviceState
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

@Composable
fun Dashboard(
    state: DeviceState,
    brightnessPercent: Int,
    events: List<CalendarEvent> = emptyList(),
    onInteraction: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAgenda: () -> Unit = {}
) {
    val clock by rememberClock()
    val highlight = AgendaState.computeHighlight(events, System.currentTimeMillis())
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(Unit) { detectTapGestures(onTap = { onInteraction() }) }) {
        ScreenTexture(Modifier.fillMaxSize())
        if (state == DeviceState.ATIVO) {
            Text("⚙", style = MaterialTheme.typography.titleLarge, color = PixelTextSecondary, modifier = Modifier.align(Alignment.TopEnd).padding(20.dp).clickable { onOpenSettings() })
        }
        when (state) {
            DeviceState.ATIVO -> ActiveContent(clock.time, clock.dateLine, brightnessPercent, highlight, onOpenAgenda, Modifier.align(Alignment.Center))
            DeviceState.REPOUSO -> RestContent(clock.time, clock.dateLine, Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun ActiveContent(
    time: String,
    dateLine: String,
    brightnessPercent: Int,
    highlight: AgendaHighlight,
    onOpenAgenda: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(time, style = MaterialTheme.typography.displayLarge, color = PixelTextPrimary)
        Spacer(Modifier.height(12.dp))
        Text(dateLine, style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)
        Spacer(Modifier.height(28.dp))
        Box(Modifier.width(160.dp).height(1.dp).background(PixelBorder))
        Spacer(Modifier.height(28.dp))
        Text(AppConfig.APP_NAME, style = MaterialTheme.typography.titleLarge, color = PixelTextSecondary)
        Spacer(Modifier.height(16.dp))
        StatusLine("● ATIVO")
        StatusLine("BRILHO $brightnessPercent%")
        Spacer(Modifier.height(40.dp))
        Box(Modifier.clickable { onOpenAgenda() }.border(1.dp, PixelBorder).padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(agendaLabel(highlight), style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.border(1.dp, PixelBorder).padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("TOQUE PARA INTERAGIR", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        }
    }
}

private fun agendaLabel(highlight: AgendaHighlight): String = when (highlight) {
    AgendaHighlight.NoEvents -> "ABRIR AGENDA"
    is AgendaHighlight.Ongoing -> "AGORA: ${highlight.event.title}"
    is AgendaHighlight.Upcoming -> "PRÓXIMO: ${highlight.event.title}"
}

@Composable
private fun RestContent(time: String, dateLine: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(time, style = MaterialTheme.typography.displayLarge, color = PixelTextPrimary)
        Spacer(Modifier.height(10.dp))
        Text(dateLine.substringBeforeLast(" •"), style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)
    }
}

@Composable
private fun StatusLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary, modifier = Modifier.padding(vertical = 2.dp))
}

@Composable
private fun ScreenTexture(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val lineSpacing = 4.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(PixelBorder.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f, StrokeCap.Butt)
            y += lineSpacing
        }
    }
}
