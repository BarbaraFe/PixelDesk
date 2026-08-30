package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.layout.IntrinsicSize
import androidx.compose.ui.geometry.Offset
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
import com.pixeldesk.ui.theme.PixelBackground
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelGreen
import com.pixeldesk.ui.theme.PixelRed
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary
import com.pixeldesk.ui.theme.PixelYellow
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatElapsedSince
import com.pixeldesk.weather.formatTemperature

/**
 * Blocos de UI reutilizados pelos dois layouts (retrato e paisagem) — nenhum deles sabe
 * em qual layout está sendo usado, só recebe dados e callbacks. Preservados literalmente
 * da 0.3/0.4 (CalendarSection, WeatherSection, ScreenTexture, Divider); TimerSection e
 * TimerFinishedOverlay são novos na 0.5.
 */

/** Linha divisória fina reutilizada entre os blocos do modo ATIVO. */
@Composable
fun DashboardDivider() {
    Spacer(modifier = Modifier.height(28.dp))
    Box(
        modifier = Modifier
            .width(160.dp)
            .height(1.dp)
            .background(PixelBorder)
    )
    Spacer(modifier = Modifier.height(28.dp))
}

/**
 * Textura extremamente sutil de linhas horizontais, lembrando a matriz de pixels de um
 * display antigo. O Canvas é redesenhado apenas quando o tamanho da tela muda (não há
 * animação nem loop), então o custo de GPU/bateria é desprezível.
 */
@Composable
fun ScreenTexture(modifier: Modifier = Modifier) {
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

/**
 * Bloco de agenda: próximo compromisso, evento em andamento, "agenda livre" ou aviso de
 * permissão. Tocar nele abre a agenda completa (ou as configurações, se o calendário
 * estiver indisponível). Preservado da 0.3.
 */
@Composable
fun CalendarSection(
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

/**
 * Bloco de clima. Cobre os estados de carregando, não configurado, indisponível (sem
 * internet e sem cache) e pronto (com indicação de dado desatualizado quando vem do
 * cache). Tocar atualiza manualmente — desabilitado durante o carregamento, para não
 * disparar duas requisições ao mesmo tempo. Preservado da 0.4.
 */
@Composable
fun WeatherSection(
    weather: WeatherUiState,
    nowMillis: Long,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isLoading = weather is WeatherUiState.Loading

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoading) {
                if (weather is WeatherUiState.NotConfigured) onOpenSettings() else onRefresh()
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (weather) {
            is WeatherUiState.Loading -> {
                Text("CLIMA", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
                Spacer(Modifier.height(6.dp))
                Text("CARREGANDO...", style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)
            }

            is WeatherUiState.NotConfigured -> {
                Text("CLIMA", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "LOCAL NÃO CONFIGURADO",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text("⚙ CONFIGURAÇÕES", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
            }

            is WeatherUiState.Unavailable -> {
                Text("CLIMA", style = MaterialTheme.typography.labelSmall, color = PixelRed)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "NÃO FOI POSSÍVEL ATUALIZAR",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text("TOQUE PARA TENTAR NOVAMENTE", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
            }

            is WeatherUiState.Ready -> {
                WeatherIcon(condition = weather.data.condition, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatTemperature(weather.data.temperature),
                        style = MaterialTheme.typography.titleLarge,
                        color = PixelTextPrimary
                    )
                }
                Text(
                    text = weather.data.condition.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary
                )

                if (weather.data.minTemperature != null && weather.data.maxTemperature != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${formatTemperature(weather.data.maxTemperature)} / ${formatTemperature(weather.data.minTemperature)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PixelTextSecondary
                    )
                }

                weather.data.feelsLike?.let { feelsLike ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "SENS. ${formatTemperature(feelsLike)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelTextSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))
                val updatedLabel = if (weather.isStale) {
                    "ATUALIZADO ${formatElapsedSince(weather.data.updatedAt, nowMillis)} • SEM CONEXÃO"
                } else {
                    "ATUALIZADO ${formatClockTime(weather.data.updatedAt)}"
                }
                Text(text = updatedLabel, style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
            }
        }
    }
}

/**
 * Bloco de timer (novo na 0.5). Quando IDLE, mostra só o botão discreto "+ TIMER" que
 * abre a tela de criação. Quando RUNNING/PAUSED, mostra a contagem e os controles de
 * pausar/continuar/cancelar. O estado FINISHED é tratado à parte, pelo
 * [TimerFinishedOverlay] — este composable não desenha nada nesse caso.
 */
@Composable
fun TimerSection(
    timer: DeskTimer,
    onCreateTimer: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit = {},
    onCancel: () -> Unit
) {
    when (timer.status) {
        TimerStatus.IDLE, TimerStatus.CANCELED -> {
            Box(
                modifier = Modifier
                    .border(width = 1.dp, color = PixelBorder)
                    .clickable { onCreateTimer() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(text = "+ TIMER", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
            }
        }

        TimerStatus.RUNNING, TimerStatus.PAUSED -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "TIMER", style = MaterialTheme.typography.labelSmall, color = PixelYellow)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = formatTimerRemaining(timer.remainingMillis),
                    style = MaterialTheme.typography.titleLarge,
                    color = PixelTextPrimary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimerActionButton(
                        text = if (timer.status == TimerStatus.RUNNING) "PAUSAR" else "CONTINUAR",
                        onClick = { if (timer.status == TimerStatus.RUNNING) onPause() else onResume() }
                    )
                    TimerActionButton(text = "REINICIAR", onClick = onRestart)
                    TimerActionButton(text = "CANCELAR", onClick = onCancel)
                }
            }
        }

        TimerStatus.FINISHED -> Unit
    }
}

/** Versão mínima do timer para o modo REPOUSO: só o número, sem controles. */
@Composable
fun TimerMiniLine(timer: DeskTimer) {
    if (timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED) {
        Text(
            text = formatTimerRemaining(timer.remainingMillis),
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary
        )
    }
}

@Composable
private fun TimerActionButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = PixelTextSecondary
        )
    }
}

/**
 * Overlay de tela cheia mostrado quando o timer chega a FINISHED, em qualquer layout ou
 * modo (ATIVO/REPOUSO). Só some quando a usuária toca em DISPENSAR — nunca some sozinho.
 */
@Composable
fun TimerFinishedOverlay(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PixelBackground.copy(alpha = 0.94f))
            .pointerInput(Unit) {
                // Absorve toques na área de fundo do overlay sem contar como interação
                // "normal" — só o botão DISPENSAR, abaixo, deve fazer algo.
                detectTapGestures { }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .border(width = 1.dp, color = PixelYellow)
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TIMER FINALIZADO",
                style = MaterialTheme.typography.titleLarge,
                color = PixelYellow,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .border(width = 1.dp, color = PixelBorder)
                    .clickable { onDismiss() }
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(text = "DISPENSAR", style = MaterialTheme.typography.labelSmall, color = PixelTextPrimary)
            }
        }
    }
}
