package com.pixeldesk.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pixeldesk.settings.UserSettings
import com.pixeldesk.ui.theme.PixelDeskTheme
import org.junit.Rule
import org.junit.Test

class SettingsScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun mostraOsValoresAtuaisDeConfiguracao() {
        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(
                        activeBrightness = 0.8f,
                        restBrightness = 0.05f,
                        restAfterMs = 30_000L,
                        nightModeEnabled = false
                    ),
                    calendarPermissionGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {}
                )
            }
        }

        composeTestRule.onNodeWithText("80%").assertExists()
        composeTestRule.onNodeWithText("5%").assertExists()
        composeTestRule.onNodeWithText("30 segundos").assertExists()
        composeTestRule.onNodeWithText("DESLIGADO").assertExists()
    }

    @Test
    fun tocarEmTempoDeRepousoAvancaParaProximaOpcao() {
        var novoValor: Long? = null

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(restAfterMs = 30_000L),
                    calendarPermissionGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = { novoValor = it },
                    onNightModeChange = {},
                    onRequestCalendarPermission = {}
                )
            }
        }

        composeTestRule.onNodeWithText("30 segundos").performClick()

        // A opção seguinte a 30_000L na lista de AppConfig.REST_DURATION_OPTIONS_MS é 60_000L (1 minuto).
        assert(novoValor == 60_000L) { "esperado 60000, obtido $novoValor" }
    }

    @Test
    fun tocarEmModoNoturnoAlternaOValor() {
        var novoValor: Boolean? = null

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(nightModeEnabled = false),
                    calendarPermissionGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = { novoValor = it },
                    onRequestCalendarPermission = {}
                )
            }
        }

        composeTestRule.onNodeWithText("DESLIGADO").performClick()

        assert(novoValor == true) { "esperado true, obtido $novoValor" }
    }

    @Test
    fun tocarEmVoltarChamaOnBack() {
        var backCalled = false

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    onBack = { backCalled = true },
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {}
                )
            }
        }

        composeTestRule.onNodeWithText("← CONFIGURAÇÕES").performClick()

        assert(backCalled) { "onBack deveria ter sido chamado" }
    }
}
