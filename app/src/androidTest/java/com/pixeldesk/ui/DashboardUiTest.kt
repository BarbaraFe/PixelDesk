package com.pixeldesk.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pixeldesk.config.AppConfig
import com.pixeldesk.state.DeviceState
import com.pixeldesk.ui.theme.PixelDeskTheme
import org.junit.Rule
import org.junit.Test

class DashboardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun modoAtivoMostraNomeDoApp() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    brightnessPercent = 100,
                    onInteraction = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.onNodeWithText(AppConfig.APP_NAME).assertExists()
    }

    @Test
    fun modoAtivoMostraTextoDeInteracao() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    brightnessPercent = 100,
                    onInteraction = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.onNodeWithText("TOQUE PARA INTERAGIR").assertExists()
    }

    @Test
    fun modoRepousoMostraHorario() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.REPOUSO,
                    brightnessPercent = 8,
                    onInteraction = {},
                    onOpenSettings = {}
                )
            }
        }

        // No modo repouso o texto "TOQUE PARA INTERAGIR" não deve mais existir.
        composeTestRule.onAllNodesWithText("TOQUE PARA INTERAGIR").assertCountEquals(0)
    }

    @Test
    fun tocarNaEngrenagemAbreConfiguracoes() {
        var settingsOpened = false

        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.ATIVO,
                    brightnessPercent = 100,
                    onInteraction = {},
                    onOpenSettings = { settingsOpened = true }
                )
            }
        }

        composeTestRule.onNodeWithText("⚙").performClick()
        assert(settingsOpened)
    }

    @Test
    fun modoRepousoNaoMostraEngrenagem() {
        composeTestRule.setContent {
            PixelDeskTheme {
                Dashboard(
                    state = DeviceState.REPOUSO,
                    brightnessPercent = 8,
                    onInteraction = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.onAllNodesWithText("⚙").assertCountEquals(0)
    }
}
