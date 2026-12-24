package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pixeldesk.calendar.AgendaState
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.clock.formatClockTime
import com.pixeldesk.clock.rememberClock
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.ui.theme.PixelYellow

/**
 * Agenda completa do dia (requisito 9). Consulta rápida, sem detalhes demais — só
 * horário e título, na mesma estética retrô do resto do app.
 */
@Composable
fun AgendaScreen(
    events: List<CalendarEvent>,
    onBack: () -> Unit
) {
    val clock by rememberClock()
    val allDay = remember(events) { AgendaState.allDayEvents(events) }
    val timed = remember(events) { AgendaState.timedEventsSorted(events) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = "← AGENDA DE HOJE",
                style = MaterialTheme.typography.titleLarge,
                color = PixelTextPrimary
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = clock.dateLine.substringBeforeLast(" •"),
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )

        Spacer(Modifier.height(12.dp))

        if (events.isEmpty()) DeskText("SEM COMPROMISSOS HOJE")
        else PagedRows(allDay + timed, rowHeight = 64) { event ->
            if (event.allDay) Text("● ${event.title}", color = PixelYellow,
                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            else AgendaRow(event)
        }
    }
}

@Composable
private fun AgendaRow(event: CalendarEvent) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.width(64.dp)) {
            Text(
                text = formatClockTime(event.startTime),
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextPrimary
            )
            Text(
                text = formatClockTime(event.endTime),
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }

        Spacer(Modifier.width(16.dp))

        Text(
            text = event.title, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextPrimary
        )
    }
}
