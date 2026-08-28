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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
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

        Spacer(Modifier.height(28.dp))

        if (allDay.isNotEmpty()) {
            allDay.forEach { event ->
                Text(
                    text = "● ${event.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelYellow,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        if (timed.isEmpty() && allDay.isEmpty()) {
            Text(
                text = "SEM COMPROMISSOS HOJE",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary
            )
        } else {
            timed.forEach { event ->
                AgendaRow(event)
                Spacer(Modifier.height(18.dp))
            }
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
            text = event.title,
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextPrimary
        )
    }
}
