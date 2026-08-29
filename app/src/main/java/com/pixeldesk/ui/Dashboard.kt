package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import com.pixeldesk.weather.WeatherUiState
import com.pixeldesk.weather.formatElapsedSince
import com.pixeldesk.weather.formatTemperature

/**
 * Tela principal do PixelDesk: relógio + data + agenda + clima, com duas variantes
 * visuais (ATIVO / REPOUSO) controladas de fora por [state]. Lógica de brilho,
 * inatividade, calendário e clima continua fora daqui — este composable só desenha e
 * repassa eventos.
 *
 * Novidade da 0.4: bloco de clima abaixo do próximo compromisso, seguindo a prioridade
 * visual pedida (1º horário, 2º compromisso, 3º clima). Tocar no bloco de clima atualiza
 * manualmente (requisito 6) — não abre nenhuma tela nova.
 *
 * Qualquer toque na tela dispara [onInteraction]. Tocar no bloco de agenda abre
 * [AgendaScreen] via [onOpenAgenda].
 */
@Composable
fun Dashboard(
    state: DeviceState,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
    onInteraction: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAgenda: () -> Unit,
    onRefreshWeather: () -> Unit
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
                weather = weather,
                nowMillis = nowMillis,
                onOpenAgenda = onOpenAgenda,
                onOpenSettings = onOpenSettings,
                onRefreshWeather = onRefreshWeather,
                modifier = Modifier.align(Alignment.Center)
            )

            DeviceState.REPOUSO -> RestContent(
                time = clock.time,
                dateLine = clock.dateLine,
                todayEvents = todayEvents,
                calendarPermissionGranted = calendarPermissionGranted,
                weather = weather,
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
    weather: WeatherUiState,
    nowMillis: Long,
    onOpenAgenda: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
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

        Divider()

        // Prioridade 2: próximo compromisso (preservado da 0.3).
        CalendarSection(
            events = todayEvents,
            calendarPermissionGranted = calendarPermissionGranted,
            nowMillis = nowMillis,
            onOpenAgenda = onOpenAgenda,
            onOpenSettings = onOpenSettings
        )

        Divider()

        // Prioridade 3: clima (novo na 0.4).
        WeatherSection(
            weather = weather,
            nowMillis = nowMillis,
            onRefresh = onRefreshWeather,
            onOpenSettings = onOpenSettings
        )
    }
}

/** Linha divisória fina reutilizada entre os blocos do modo ATIVO. */
@Composable
private fun Divider() {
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
 * Bloco central de agenda do modo ATIVO: próximo compromisso, evento em andamento,
 * "agenda livre" ou aviso de permissão. Tocar nele abre a agenda completa (ou as
 * configurações, se o calendário estiver indisponível). Preservado da 0.3.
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

/**
 * Bloco de clima do modo ATIVO (novo na 0.4). Cobre os estados de carregando, não
 * configurado, indisponível (sem internet e sem cache) e pronto (com indicação de dado
 * desatualizado quando vem do cache). Tocar atualiza manualmente — desabilitado durante
 * o carregamento, para não disparar duas requisições ao mesmo tempo (requisito 6).
 */
@Composable
private fun WeatherSection(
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

@Composable
private fun RestContent(
    time: String,
    dateLine: String,
    todayEvents: List<CalendarEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherUiState,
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

        // Clima reduzido no repouso (requisito 19): só temperatura + condição, sem
        // "atualizado", sem controles. Nada aparece se ainda não houver um clima pronto.
        if (weather is WeatherUiState.Ready) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = formatTemperature(weather.data.temperature),
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextSecondary
            )
            Text(
                text = weather.data.condition.label,
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }

        // Resumo mínimo de agenda no repouso (preservado da 0.3) — só quando o
        // calendário está disponível; se não estiver, o repouso fica igual ao da 0.2.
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
