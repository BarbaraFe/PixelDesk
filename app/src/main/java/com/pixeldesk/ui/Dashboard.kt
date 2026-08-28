package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pixeldesk.calendar.AgendaHighlight
import com.pixeldesk.calendar.AgendaState
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.clock.formatClockTime
import com.pixeldesk.clock.rememberClock
import com.pixeldesk.clock.rememberNowMillis
import com.pixeldesk.state.DeviceState
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelGreen
import com.pixeldesk.ui.theme.PixelRed
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.ui.theme.PixelYellow

/**
 * Tela principal do PixelDesk: relógio + data + destaque de agenda, com duas variantes
 * visuais (ATIVO / REPOUSO) controladas de fora por [state]. Lógica de brilho,
 * inatividade e calendário continua fora daqui — este composable só desenha e repassa
 * eventos.
 *
 * Novidade da 0.3: o bloco de status "PIXELDESK / ● ATIVO / BRILHO %" da 0.2 deu lugar
 * ao próximo compromisso (ou ao aviso de calendário indisponível). O brilho continua
 * funcionando exatamente igual por trás — só deixou de ter uma linha própria na tela,
 * já que os novos mockups da 0.3 não a incluem mais.
 *
 * Qualquer toque na tela dispara [onInteraction]. Tocar no bloco de agenda abre
 * [AgendaScreen] via [onOpenAgenda].
 */
@Composable
fun Dashboard(
    state: DeviceState,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    onInteraction: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAgenda: () -> Unit
) {
    val clock by rememberClock()
    val nowMillis by rememberNowMillis()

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

        when (state) {
            DeviceState.ATIVO -> ActiveContent(
                time = clock.time,
                dateLine = clock.dateLine,
                todayEvents = todayEvents,
                calendarPermissionGranted = calendarPermissionGranted,
                nowMillis = nowMillis,
                onOpenAgenda = onOpenAgenda,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.align(Alignment.Center)
            )

            DeviceState.REPOUSO -> RestContent(
                time = clock.time,
                dateLine = clock.dateLine,
                todayEvents = todayEvents,
                calendarPermissionGranted = calendarPermissionGranted,
                nowMillis = nowMillis,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun ActiveContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    nowMillis: Long,
    onOpenAgenda: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.displayLarge,
            color = PixelTextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = dateLine,
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Linha divisória fina separando o relógio do bloco de agenda — reforça a
        // separação visual entre modo ATIVO e REPOUSO (mantida da 0.2).
        Box(
            modifier = Modifier
                .width(160.dp)
                .height(1.dp)
                .background(PixelBorder)
        )

        Spacer(modifier = Modifier.height(28.dp))

        CalendarSection(
            events = todayEvents,
            calendarPermissionGranted = calendarPermissionGranted,
            nowMillis = nowMillis,
            onOpenAgenda = onOpenAgenda,
            onOpenSettings = onOpenSettings
        )
    }
}

/**
 * Bloco central de agenda do modo ATIVO: próximo compromisso, evento em andamento,
 * "agenda livre" ou aviso de permissão — dependendo do estado atual (requisitos 5, 6, 7
 * e 2). Tocar nele abre a agenda completa (ou as configurações, se o calendário estiver
 * indisponível).
 */
@Composable
private fun CalendarSection(
    events: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    nowMillis: Long,
    onOpenAgenda: () -> Unit,
    onOpenSettings: () -> Unit
) {
    if (!calendarPermissionGranted) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenSettings() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "CALENDÁRIO INDISPONÍVEL",
                style = MaterialTheme.typography.labelSmall,
                color = PixelRed
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ACESSO NÃO AUTORIZADO",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "⚙ CONFIGURAÇÕES",
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }
        return
    }

    val highlight = remember(events, nowMillis) { AgendaState.computeHighlight(events, nowMillis) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenAgenda() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (highlight) {
            is AgendaHighlight.NoEvents -> {
                Text(
                    text = "SEM MAIS COMPROMISSOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelTextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "AGENDA LIVRE",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )
            }

            is AgendaHighlight.Upcoming -> {
                Text(
                    text = "PRÓXIMO COMPROMISSO",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelYellow
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = highlight.event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${formatClockTime(highlight.event.startTime)} → ${formatClockTime(highlight.event.endTime)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "COMEÇA EM",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelTextSecondary
                )
                Text(
                    text = AgendaState.formatCountdown(highlight.event.startTime - nowMillis),
                    style = MaterialTheme.typography.titleLarge,
                    color = PixelYellow
                )
            }

            is AgendaHighlight.Ongoing -> {
                Text(
                    text = "EM ANDAMENTO",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelGreen
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = highlight.event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextPrimary,
                    textAlign = TextAlign.Center
                )
                if (highlight.simultaneousCount > 0) {
                    val sufixo = if (highlight.simultaneousCount > 1) "s" else ""
                    Text(
                        text = "+ ${highlight.simultaneousCount} outro evento$sufixo",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelTextSecondary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${formatClockTime(highlight.event.startTime)} → ${formatClockTime(highlight.event.endTime)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "TERMINA EM",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelTextSecondary
                )
                Text(
                    text = AgendaState.formatCountdown(highlight.event.endTime - nowMillis),
                    style = MaterialTheme.typography.titleLarge,
                    color = PixelGreen
                )
            }
        }
    }
}

@Composable
private fun RestContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.displayLarge,
            color = PixelTextPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            // No repouso a interface fica ainda mais minimalista: mostramos só
            // "SEG • 24 AGO", sem o ano, para reduzir a quantidade de informação na tela.
            text = dateLine.substringBeforeLast(" •"),
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )

        // Resumo mínimo de agenda no repouso (requisito 18) — só quando o calendário
        // está disponível; se não estiver, o repouso fica exatamente como na 0.2.
        if (calendarPermissionGranted) {
            val highlight = remember(todayEvents, nowMillis) {
                AgendaState.computeHighlight(todayEvents, nowMillis)
            }

            Spacer(modifier = Modifier.height(20.dp))

            when (highlight) {
                is AgendaHighlight.NoEvents -> {
                    Text(
                        text = "AGENDA LIVRE",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelTextSecondary
                    )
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
                    Text(
                        text = "EM ANDAMENTO",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelTextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Textura extremamente sutil de linhas horizontais, lembrando a matriz de pixels de um
 * display antigo. O Canvas é redesenhado apenas quando o tamanho da tela muda (não há
 * animação nem loop), então o custo de GPU/bateria é desprezível — atende ao requisito
 * de que o efeito não pode pesar no dispositivo.
 */
@Composable
private fun ScreenTexture(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val lineSpacing = 4.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = PixelBorder.copy(alpha = 0.06f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
                cap = StrokeCap.Butt
            )
            y += lineSpacing
        }
    }
}
