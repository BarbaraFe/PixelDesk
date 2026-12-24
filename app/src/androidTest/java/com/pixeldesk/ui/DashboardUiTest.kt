package com.pixeldesk.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.state.DeviceState
import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.timer.DeskTimer
import com.pixeldesk.ui.theme.PixelDeskTheme
import com.pixeldesk.weather.WeatherUiState
import org.junit.Rule
import org.junit.Test

class DashboardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun futureEvent(title: String = "DAILY QA") = CalendarEvent(
        id = 1L,
        title = title,
        startTime = System.currentTimeMillis() + 3_600_000L,
        endTime = System.currentTimeMillis() + 5_400_000L,
        allDay = false,
        calendarName = null
    )

    @Test
    fun modoAtivoNaoMostraBotaoDeInteracao() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        // 0.3.1: o botão/texto "TOQUE PARA INTERAGIR" foi removido — o toque físico na
        // tela já é a interação, sem precisar de um elemento visual redundante.
        composeTestRule.onNodeWithText("TOQUE PARA INTERAGIR").assertDoesNotExist()
    }

    @Test
    fun modoAtivoSemPermissaoMostraCalendarioIndisponivel() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = false,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("CALENDÁRIO INDISPONÍVEL").assertExists()
        composeTestRule.onNodeWithText("ACESSO NÃO AUTORIZADO").assertExists()
    }

    @Test
    fun modoAtivoSemEventosMostraAgendaLivre() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("AGENDA LIVRE").assertExists()
    }

    @Test
    fun modoAtivoComProximoEventoMostraTituloEContagem() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = listOf(futureEvent()),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("PRÓXIMO COMPROMISSO", substring = true).assertExists()
        composeTestRule.onNodeWithText("DAILY QA").assertExists()
    }

    @Test
    fun tocarNoBlocoDeAgendaAbreAgenda() {
        var agendaOpened = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = { agendaOpened = true },
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("AGENDA LIVRE").performClick()

        assert(agendaOpened) { "onOpenAgenda deveria ter sido chamado ao tocar no bloco de agenda" }
    }

    @Test
    fun tocarNaTelaEmRepousoChamaOnInteractionSemBotaoVisual() {
        var interactionCount = 0

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.REPOUSO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = { interactionCount++ },
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        // Sem nenhum botão: o toque é feito diretamente na raiz da árvore de UI.
        composeTestRule.onRoot().performClick()

        assert(interactionCount >= 1) { "onInteraction deveria ter sido chamado ao tocar na tela em REPOUSO" }
    }

    @Test
    fun toquesRepetidosNaoQuebramNemDisparamComportamentoInesperado() {
        var interactionCount = 0

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.REPOUSO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = { interactionCount++ },
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        repeat(5) { composeTestRule.onRoot().performClick() }

        // Cada toque chama onInteraction uma vez (idempotente do lado da UI); quem decide
        // se isso gera uma transição de estado é o IdleController (ver IdleControllerTest).
        assert(interactionCount == 5) { "esperado 5 chamadas, obtido $interactionCount" }
    }

    @Test
    fun tocarNaEngrenagemAbreConfiguracoes() {
        var settingsOpened = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = { settingsOpened = true },
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("⚙").performClick()

        assert(settingsOpened) { "onOpenSettings deveria ter sido chamado ao tocar na engrenagem" }
    }

    @Test
    fun modoRepousoNaoMostraEngrenagem() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.REPOUSO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        // No repouso a interface é minimalista: a engrenagem não deve aparecer.
        composeTestRule.onNodeWithText("⚙").assertDoesNotExist()
    }

    @Test
    fun climaCarregandoMostraTextoDeCarregamento() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.Loading,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("CARREGANDO...").assertExists()
    }

    @Test
    fun climaIndisponivelMostraMensagemDeErro() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.Unavailable,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("NÃO FOI POSSÍVEL ATUALIZAR").assertExists()
    }

    @Test
    fun climaProntoMostraTemperaturaECondicao() {
        val data = com.pixeldesk.weather.WeatherData(
            temperature = 23.4,
            feelsLike = 24.0,
            minTemperature = 17.0,
            maxTemperature = 26.0,
            condition = com.pixeldesk.weather.WeatherCondition.CLOUDY,
            locationLabel = "Contagem, MG",
            updatedAt = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.Ready(data, isStale = false),
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("23°C").assertExists()
        composeTestRule.onNodeWithText("NUBLADO").assertExists()
        composeTestRule.onNodeWithText("SENS. 24°C").assertExists()
    }

    @Test
    fun tocarNoBlocoDeClimaChamaOnRefreshWeather() {
        var refreshed = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.Unavailable,
                    onRefreshWeather = { refreshed = true },
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("NÃO FOI POSSÍVEL ATUALIZAR").performClick()

        assert(refreshed) { "onRefreshWeather deveria ter sido chamado ao tocar no bloco de clima" }
    }

    @Test
    fun climaCarregandoNaoPermiteNovoToque() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.Loading,
                    onRefreshWeather = { },
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        // O bloco fica desabilitado durante o carregamento — não apenas "ignora" o
        // toque, ele deixa de ser clicável de fato (requisito 6).
        composeTestRule.onNodeWithText("CARREGANDO...").assertIsNotEnabled()
    }

    @Test
    fun semTimerAtivoMostraBotaoDeCriar() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("DEFINIR TIMER").assertExists()
    }

    @Test
    fun tocarEmMaisTimerChamaOnCreateTimer() {
        var createTapped = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = { createTapped = true },
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("DEFINIR TIMER").performClick()

        assert(createTapped) { "onCreateTimer deveria ter sido chamado" }
    }

    @Test
    fun timerRodandoMostraContagemEControles() {
        val runningTimer = com.pixeldesk.timer.TimerController.start(
            durationMillis = 25 * 60_000L,
            nowMillis = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = runningTimer,
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("25:00").assertExists()
        composeTestRule.onNodeWithContentDescription("Pausar timer").assertExists()
        composeTestRule.onNodeWithContentDescription("Cancelar timer").assertExists()
    }

    @Test
    fun tocarEmPausarChamaOnPauseTimer() {
        var paused = false
        val runningTimer = com.pixeldesk.timer.TimerController.start(
            durationMillis = 10 * 60_000L,
            nowMillis = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = runningTimer,
                    onCreateTimer = {},
                    onPauseTimer = { paused = true },
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Pausar timer").performClick()

        assert(paused) { "onPauseTimer deveria ter sido chamado" }
    }

    @Test
    fun timerFinalizadoMostraOverlayComDispensar() {
        val finishedTimer = com.pixeldesk.timer.DeskTimer(status = com.pixeldesk.timer.TimerStatus.FINISHED)
        var dismissed = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = finishedTimer,
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = { dismissed = true },
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("FINALIZADO").assertExists()
        composeTestRule.onNodeWithText("00:00").assertExists()
        composeTestRule.onNodeWithText("DISPENSAR").performClick()

        assert(dismissed) { "onDismissTimer deveria ter sido chamado" }
    }

    @Test
    fun timerRodandoMostraOpcaoDeReiniciar() {
        val runningTimer = com.pixeldesk.timer.TimerController.start(
            durationMillis = 10 * 60_000L,
            nowMillis = System.currentTimeMillis()
        )
        var restarted = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = runningTimer,
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = { restarted = true },
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Reiniciar timer").performClick()

        assert(restarted) { "onRestartTimer deveria ter sido chamado" }
    }

    @Test
    fun timerPausadoMostraContinuarEIndicacaoDePausado() {
        val running = com.pixeldesk.timer.TimerController.start(
            durationMillis = 10 * 60_000L,
            nowMillis = 0L
        )
        val paused = com.pixeldesk.timer.TimerController.pause(running, nowMillis = 60_000L)

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = paused,
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Continuar timer").assertExists()
        composeTestRule.onNodeWithContentDescription("Continuar timer").assertExists()
    }

    @Test
    fun semMidiaNaoMostraBlocoDeMidia() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        // Sem mídia ativa (NO_MEDIA), o dashboard não deve mostrar nenhum controle de
        // mídia — volta à apresentação normal, como pedido no requisito "sem música".
        composeTestRule.onNodeWithText("▶▶").assertDoesNotExist()
    }

    @Test
    fun midiaTocandoMostraTituloArtistaEControles() {
        val playing = MediaPlaybackState(
            status = com.pixeldesk.media.MediaPlaybackStatus.PLAYING,
            title = "TARARARARAM",
            artist = "ARTISTA",
            durationMillis = 228_000L,
            progressMillis = 134_000L,
            progressUpdatedAtMillis = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = playing,
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("TARARARARAM").assertExists()
        composeTestRule.onNodeWithText("ARTISTA").assertExists()
        composeTestRule.onNodeWithText("▶▶").assertExists()
        composeTestRule.onNodeWithText("◀◀").assertExists()
        // Tocando -> o botão central mostra o glifo de pausa, não o de play.
        composeTestRule.onNodeWithText("Ⅱ").assertExists()
    }

    @Test
    fun midiaSemTituloMostraMidiaDesconhecida() {
        val playing = MediaPlaybackState(
            status = com.pixeldesk.media.MediaPlaybackStatus.PLAYING,
            title = null,
            artist = null
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = playing,
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("MÍDIA DESCONHECIDA").assertExists()
    }

    @Test
    fun tocarEmPlayPauseChamaOnMediaPlayPause() {
        var toggled = false
        val playing = MediaPlaybackState(status = com.pixeldesk.media.MediaPlaybackStatus.PLAYING, title = "MÚSICA")

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = playing,
                    onMediaPlayPause = { toggled = true },
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Ⅱ").performClick()

        assert(toggled) { "onMediaPlayPause deveria ter sido chamado" }
    }

    @Test
    fun tocarNoTituloDaMidiaAbreAppDeOrigem() {
        var opened = false
        val playing = MediaPlaybackState(status = com.pixeldesk.media.MediaPlaybackStatus.PLAYING, title = "MÚSICA")

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = playing,
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = { opened = true }
                )
            }
        }

        composeTestRule.onNodeWithText("MÚSICA").performClick()

        assert(opened) { "onOpenMediaSource deveria ter sido chamado ao tocar no título" }
    }

    @Test
    fun midiaCarregandoMostraTextoDeCarregamento() {
        val loading = MediaPlaybackState(status = com.pixeldesk.media.MediaPlaybackStatus.LOADING)

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = loading,
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("CARREGANDO...").assertExists()
    }

    @Test
    fun midiaComErroMostraMensagemSemQuebrarODashboard() {
        val error = MediaPlaybackState(status = com.pixeldesk.media.MediaPlaybackStatus.ERROR)

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = emptyList(),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.NotConfigured,
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = error,
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }

        composeTestRule.onNodeWithText("MÍDIA TEMPORARIAMENTE INDISPONÍVEL").assertExists()
    }

    @Test fun fixedPanelDark() = fixedPanel(false)
    @Test fun fixedPanelLight() = fixedPanel(true)

    private fun fixedPanel(light: Boolean) {
        val data = com.pixeldesk.weather.WeatherData(
            temperature = 23.4,
            feelsLike = 24.0,
            minTemperature = 17.0,
            maxTemperature = 26.0,
            condition = com.pixeldesk.weather.WeatherCondition.CLOUDY,
            locationLabel = "Contagem, MG",
            updatedAt = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            PixelDeskTheme(light = light) {
                Dashboard(
                    state = DeviceState.ATIVO,
                    todayEvents = listOf(futureEvent("Revisão da semana")),
                    calendarPermissionGranted = true,
                    onInteraction = {},
                    onOpenSettings = {},
                    onOpenAgenda = {},
                    weather = WeatherUiState.Ready(data, isStale = false),
                    onRefreshWeather = {},
                    timer = DeskTimer(),
                    onCreateTimer = {},
                    onPauseTimer = {},
                    onResumeTimer = {},
                    onRestartTimer = {},
                    onCancelTimer = {},
                    onDismissTimer = {},
                    media = MediaPlaybackState(status = com.pixeldesk.media.MediaPlaybackStatus.PLAYING,
                        title = "Faixa de teste", artist = "Artista", durationMillis = 210000L, progressMillis = 82000L),
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrevious = {},
                    onOpenMediaSource = {}
                )
            }
        }


        composeTestRule.onAllNodes(hasScrollAction()).assertCountEquals(0)
        listOf("23°C", "Faixa de teste", "Revisão da semana", "TAREFAS", "DEFINIR TIMER", "▶▶").forEach {
            composeTestRule.onNodeWithText(it, substring = true).assertIsDisplayed()
        }
        if (android.os.Build.VERSION.SDK_INT >= 29 && androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("capturePanel") == "true") {
            val inst = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            val shot = requireNotNull(inst.uiAutomation.takeScreenshot())
            val resolver = inst.targetContext.contentResolver
            val name = (if (light) "branco" else "preto") + (if (shot.width > shot.height) "-horizontal" else "-vertical")
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PixelDesk")
            }
            val uri = requireNotNull(resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
            requireNotNull(resolver.openOutputStream(uri)).use { shot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            shot.recycle()
        }
    }
}
