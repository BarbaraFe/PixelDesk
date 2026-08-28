package com.pixeldesk.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.ui.theme.PixelDeskTheme
import org.junit.Rule
import org.junit.Test

class AgendaScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun semEventosMostraMensagemDeAgendaVazia() {
        composeTestRule.setContent {
            PixelDeskTheme {
                AgendaScreen(events = emptyList(), onBack = {})
            }
        }

        composeTestRule.onNodeWithText("SEM COMPROMISSOS HOJE").assertExists()
    }

    @Test
    fun mostraEventoComHorarioETitulo() {
        val now = System.currentTimeMillis()
        val event = CalendarEvent(
            id = 1L,
            title = "DAILY",
            startTime = now,
            endTime = now + 900_000L,
            allDay = false,
            calendarName = null
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                AgendaScreen(events = listOf(event), onBack = {})
            }
        }

        composeTestRule.onNodeWithText("DAILY").assertExists()
    }

    @Test
    fun mostraEventoDeDiaInteiroComMarcador() {
        val event = CalendarEvent(
            id = 1L,
            title = "FERIADO",
            startTime = 0L,
            endTime = 86_400_000L,
            allDay = true,
            calendarName = null
        )

        composeTestRule.setContent {
            PixelDeskTheme {
                AgendaScreen(events = listOf(event), onBack = {})
            }
        }

        composeTestRule.onNodeWithText("● FERIADO").assertExists()
    }

    @Test
    fun tocarEmVoltarChamaOnBack() {
        var backCalled = false

        composeTestRule.setContent {
            PixelDeskTheme {
                AgendaScreen(events = emptyList(), onBack = { backCalled = true })
            }
        }

        composeTestRule.onNodeWithText("← AGENDA DE HOJE").performClick()

        assert(backCalled) { "onBack deveria ter sido chamado" }
    }
}
