package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pixeldesk.calendar.AgendaHighlight
import com.pixeldesk.calendar.AgendaState
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.clock.formatClockTime
import com.pixeldesk.timer.DeskTimer
import com.pixeldesk.timer.TimerStatus
import com.pixeldesk.timer.formatTimerRemaining
import com.pixeldesk.ui.theme.PixelAmber
import com.pixeldesk.ui.theme.PixelBackground
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelRed
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatElapsedSince
import com.pixeldesk.weather.formatTemperature

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
internal fun DeskText(value: String, modifier: Modifier = Modifier, points: Int = 14,
    color: Color = PixelTextPrimary) {
    Text(value, modifier, color = color, fontSize = points.sp, lineHeight = (points + 3).sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
}

@Composable
internal fun Action(label: String, description: String, tap: () -> Unit) {
    Box(Modifier.size(43.dp).semantics { contentDescription = description }.clickable(onClick = tap),
        contentAlignment = Alignment.Center) {
        DeskText(label, points = if (label.length == 1) 21 else 14)
    }
}

@Composable
internal fun Rule() {
    Row(Modifier.fillMaxWidth().height(1.dp)) {
        Box(Modifier.width(16.dp).fillMaxHeight().background(PixelAmber))
        Spacer(Modifier.width(4.dp))
        Box(Modifier.weight(1f).fillMaxHeight().background(PixelBorder))
    }
}

@Composable
internal fun SmilingBot(active: Boolean, playing: Boolean = false) {
    var blink by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        blink = false
        while (active) {
            delay(5200)
            blink = true
            delay(160)
            blink = false
        }
    }
    val ink = PixelTextPrimary
    val orange = PixelAmber
    Canvas(Modifier.size(30.dp)) {
        val unit = size.width / 15
        fun block(x: Int, y: Int, w: Int, h: Int, c: Color = ink) =
            drawRect(c, Offset(x * unit, y * unit), Size(w * unit, h * unit))
        block(7,1,1,3)
        block(6,0,3,2,orange)
        block(3,4,9,1)
        block(2,5,1,7)
        block(12,5,1,7)
        block(3,12,9,1)
        block(0,7,2,3,orange)
        block(13,7,2,3,orange)
        for (x in listOf(4,9)) block(x, if (blink || !active) 7 else 6,2,if (blink || !active) 1 else 2)
        block(5,9,1,1)
        block(9,9,1,1)
        block(6,10,3,if (playing && active && !blink) 2 else 1, if (playing && active) orange else ink)
    }
}

@Composable
internal fun ClockFace(time: String, date: String, weather: WeatherUiState, active: Boolean,
    refresh: () -> Unit, settings: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth * .83f, (maxHeight - 83.dp).coerceAtLeast(28.dp) * 3.55f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                OrbitPlate(time)
                PixelClock(time, Modifier.width(width).background(com.pixeldesk.ui.theme.PixelBackground.copy(alpha = .89f)))
            }
            DeskText(date, points = 13)
            Row(Modifier.height(39.dp).clickable(enabled = active && weather !is WeatherUiState.Loading) {
                if (weather is WeatherUiState.NotConfigured) settings() else refresh()
            }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                when (weather) {
                    is WeatherUiState.Ready -> {
                        WeatherIcon(weather.data.condition, Modifier.size(21.dp))
                        DeskText(formatTemperature(weather.data.temperature), points = 16)
                        DeskText(weather.data.condition.label, Modifier.weight(1f, false), 11, PixelTextSecondary)
                        if (weather.isStale) DeskText("CACHE", points = 10, color = PixelAmber)
                        else weather.data.feelsLike?.let { DeskText("SENS. ${formatTemperature(it)}", points = 10, color = PixelTextSecondary) }
                    }
                    WeatherUiState.Loading -> DeskText("CARREGANDO...")
                    WeatherUiState.Unavailable -> DeskText("NÃO FOI POSSÍVEL ATUALIZAR", points = 12)
                    WeatherUiState.NotConfigured -> DeskText("CONFIGURAR CLIMA", points = 12, color = PixelAmber)
                }
            }
        }
    }
}

@Composable
internal fun DeskAgenda(events: List<CalendarEvent>, granted: Boolean, now: Long, active: Boolean,
    open: () -> Unit, settings: () -> Unit) {
    val highlight = AgendaState.computeHighlight(events, now)
    val event = when (highlight) {
        is AgendaHighlight.Ongoing -> highlight.event
        is AgendaHighlight.Upcoming -> highlight.event
        else -> events.firstOrNull { it.allDay }
    }
    Column(Modifier.fillMaxSize().clickable(enabled = active) { if (granted) open() else settings() },
        verticalArrangement = Arrangement.Center) {
        DeskText(when {
            !granted -> "CALENDÁRIO INDISPONÍVEL"
            event == null -> "01  /  AGENDA"
            event.allDay -> "DIA INTEIRO"
            event.isOngoing(now) -> "EM ANDAMENTO"
            else -> "01  /  PRÓXIMO COMPROMISSO"
        }, points = 11, color = PixelAmber)
        Spacer(Modifier.height(4.dp))
        DeskText(if (!granted) "ACESSO NÃO AUTORIZADO" else event?.title ?: "AGENDA LIVRE", points = 16)
        if (granted && event != null && !event.allDay) {
            DeskText(formatClockTime(event.startTime) + " – " + formatClockTime(event.endTime),
                points = 12, color = PixelTextSecondary)
        } else if (granted && events.isNotEmpty()) {
            DeskText("Ver agenda completa", points = 12, color = PixelTextSecondary)
        }
    }
}

@Composable
internal fun TimerStrip(timer: DeskTimer, active: Boolean, create: () -> Unit,
    pause: () -> Unit, resume: () -> Unit, restart: () -> Unit, cancel: () -> Unit) {
    if (timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED) {
        val running = timer.status == TimerStatus.RUNNING
        DeskText(formatTimerRemaining(timer.remainingMillis), points = 14, color = PixelAmber)
        if (active) {
            Action(if (running) "Ⅱ" else "▶", if (running) "Pausar timer" else "Continuar timer", if (running) pause else resume)
            Action("↻", "Reiniciar timer", restart)
            Action("×", "Cancelar timer", cancel)
        }
    } else if (active) {
        DeskText("DEFINIR TIMER", Modifier.clickable(onClick = create).padding(10.dp), 11, PixelTextSecondary)
    }
}

/**
 * Comando de texto com uma linha fina embaixo, em vez de um botão com caixa — a
 * linguagem visual de "ação" do redesign inspirado em Nothing OS/CMF: linhas e
 * tipografia no lugar de cards. A largura da linha acompanha a largura real do texto
 * (via IntrinsicSize), sem precisar estimar por contagem de caracteres.
 */
@Composable
fun RetroTextAction(text: String, color: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Min)
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = color)
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(color.copy(alpha = 0.5f))
        )
    }
}

/**
 * Overlay de tela cheia mostrado quando o timer chega a FINISHED, em qualquer layout ou
 * modo (ATIVO/REPOUSO). Só some quando a usuária toca em DISPENSAR — nunca some sozinho.
 * Redesign: sem painel com borda ao redor — o próprio fundo escurecido e a cor âmbar já
 * dão o destaque necessário, mantendo a filosofia "sem cards".
 */
@Composable
fun TimerFinishedOverlay(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PixelBackground.copy(alpha = 0.96f))
            .pointerInput(Unit) {
                // Absorve toques na área de fundo do overlay sem contar como interação
                // "normal" — só o comando DISPENSAR, abaixo, deve fazer algo.
                detectTapGestures { }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TIMER",
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "00:00",
                style = MaterialTheme.typography.displayMedium,
                color = PixelAmber
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "FINALIZADO",
                style = MaterialTheme.typography.titleLarge,
                color = PixelAmber,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            RetroTextAction(text = "DISPENSAR", color = PixelTextPrimary, onClick = onDismiss)
        }
    }
}
