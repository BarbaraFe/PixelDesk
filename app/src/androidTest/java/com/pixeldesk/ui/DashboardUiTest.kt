package com.pixeldesk.ui

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.state.DeviceState
import com.pixeldesk.ui.theme.PixelDeskTheme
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
                    onOpenAgenda = {}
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
                    onOpenAgenda = {}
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
                    onOpenAgenda = {}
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
                    onOpenAgenda = {}
                )
            }
        }

        composeTestRule.onNodeWithText("PRÓXIMO COMPROMISSO").assertExists()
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
                    onOpenAgenda = { agendaOpened = true }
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
                    onOpenAgenda = {}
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
                    onOpenAgenda = {}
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
                    onOpenAgenda = {}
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
                    onOpenAgenda = {}
                )
            }
        }

        // No repouso a interface é minimalista: a engrenagem não deve aparecer.
        composeTestRule.onNodeWithText("⚙").assertDoesNotExist()
    }
}
