package com.pixeldesk.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performClick
import com.pixeldesk.settings.OrientationMode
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
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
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
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = { novoValor = it },
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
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
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = { novoValor = it },
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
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
                    mediaAccessGranted = true,
                    onBack = { backCalled = true },
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
                )
            }
        }

        composeTestRule.onNodeWithText("← CONFIGURAÇÕES").performClick()

        assert(backCalled) { "onBack deveria ter sido chamado" }
    }

    @Test
    fun mostraCidadeEIntervaloDeClimaConfigurados() {
        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(
                        weatherCity = "Brasília, DF",
                        weatherUpdateIntervalMs = 30 * 60_000L
                    ),
                    calendarPermissionGranted = true,
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Brasília, DF").assertExists()
        composeTestRule.onNodeWithText("30 minutos").assertExists()
    }

    @Test
    fun tocarEmAtualizacaoDeClimaAvancaParaProximaOpcao() {
        var novoValor: Long? = null

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(weatherUpdateIntervalMs = 30 * 60_000L),
                    calendarPermissionGranted = true,
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = { novoValor = it },
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
                )
            }
        }

        composeTestRule.onNodeWithText("30 minutos").performClick()

        // Próxima opção depois de 30min na lista é 60min (1 hora).
        assert(novoValor == 60 * 60_000L) { "esperado ${60 * 60_000L}, obtido $novoValor" }
    }

    @Test
    fun mostraOpcaoDeOrientacaoSelecionada() {
        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(orientationMode = OrientationMode.PORTRAIT),
                    calendarPermissionGranted = true,
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
                )
            }
        }

        composeTestRule.onNodeWithText("VERTICAL").assertExists()
        composeTestRule.onNodeWithText("HORIZONTAL").assertExists()
        composeTestRule.onNodeWithText("AUTOMÁTICA").assertExists()
    }

    @Test
    fun tocarEmHorizontalChamaOnOrientationModeChange() {
        var novoValor: OrientationMode? = null

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(orientationMode = OrientationMode.AUTO),
                    calendarPermissionGranted = true,
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = { novoValor = it },
                    onRequestMediaAccess = {}
                )
            }
        }

        composeTestRule.onNodeWithText("HORIZONTAL").performClick()

        assert(novoValor == OrientationMode.LANDSCAPE) { "esperado LANDSCAPE, obtido $novoValor" }
    }

    @Test
    fun mostraAcessoDeMidiaPermitido() {
        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    mediaAccessGranted = true,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = {}
                )
            }
        }

        // "PERMITIDO" aparece duas vezes quando calendário E mídia estão liberados
        // (uma linha para cada) — confere a contagem em vez de buscar um nó único.
        composeTestRule.onAllNodesWithText("PERMITIDO").assertCountEquals(2)
        composeTestRule.onNodeWithText("MÍDIA").assertExists()
    }

    @Test
    fun tocarEmAcessoDeMidiaNaoAutorizadoChamaOnRequestMediaAccess() {
        var requested = false

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    mediaAccessGranted = false,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onRequestMediaAccess = { requested = true }
                )
            }
        }

        composeTestRule.onNodeWithText("NÃO AUTORIZADO — TOQUE PARA PEDIR").performClick()

        assert(requested) { "onRequestMediaAccess deveria ter sido chamado" }
    }
}
