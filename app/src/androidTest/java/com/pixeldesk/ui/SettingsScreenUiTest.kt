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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("BRILHO").performClick()
        composeTestRule.onNodeWithText("80%").assertExists()
        composeTestRule.onNodeWithText("5%").assertExists()
        composeTestRule.onNodeWithText("←  BRILHO").performClick()
        composeTestRule.onNodeWithText("REPOUSO").performClick()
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = { novoValor = it },
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("REPOUSO").performClick()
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = { novoValor = it },
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("REPOUSO").performClick()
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = { backCalled = true },
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("CLIMA").performClick()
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = { novoValor = it },
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("CLIMA").performClick()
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("ORIENTAÇÃO").performClick()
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
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = { novoValor = it },
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("ORIENTAÇÃO").performClick()
        composeTestRule.onNodeWithText("HORIZONTAL").performClick()

        assert(novoValor == OrientationMode.LANDSCAPE) { "esperado LANDSCAPE, obtido $novoValor" }
    }

    @Test
    fun mostraStatusConectadoDoSpotify() {
        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("SPOTIFY").performClick()
        composeTestRule.onNodeWithText("←  SPOTIFY").assertExists()
        composeTestRule.onNodeWithText("CONECTADO").assertExists()
        composeTestRule.onNodeWithText("DESCONECTAR").assertExists()
    }

    @Test
    fun tocarEmConectarSpotifyChamaOnConnectSpotify() {
        var connected = false

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.NOT_CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = { connected = true },
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("SPOTIFY").performClick()
        composeTestRule.onNodeWithText("NÃO CONECTADO").assertExists()
        composeTestRule.onNodeWithText("CONECTAR SPOTIFY").performClick()

        assert(connected) { "onConnectSpotify deveria ter sido chamado" }
    }

    @Test
    fun tocarEmDesconectarChamaOnDisconnectSpotify() {
        var disconnected = false

        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.CONNECTED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = { disconnected = true }
                )
            }
        }

        composeTestRule.onNodeWithText("SPOTIFY").performClick()
        composeTestRule.onNodeWithText("DESCONECTAR").performClick()

        assert(disconnected) { "onDisconnectSpotify deveria ter sido chamado" }
    }

    @Test
    fun sessaoExpiradaOfereceConectarNovamente() {
        composeTestRule.setContent {
            PixelDeskTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    calendarPermissionGranted = true,
                    spotifyAuthState = com.pixeldesk.spotify.SpotifyAuthState.TOKEN_EXPIRED,
                    onBack = {},
                    onActiveBrightnessChange = {},
                    onRestBrightnessChange = {},
                    onRestAfterMsChange = {},
                    onNightModeChange = {},
                    onRequestCalendarPermission = {},
                    onWeatherCityChange = {},
                    onWeatherUpdateIntervalChange = {},
                    onOrientationModeChange = {},
                    onConnectSpotify = {},
                    onDisconnectSpotify = {}
                )
            }
        }

        composeTestRule.onNodeWithText("SPOTIFY").performClick()
        composeTestRule.onNodeWithText("SESSÃO EXPIRADA").assertExists()
        composeTestRule.onNodeWithText("CONECTAR SPOTIFY").assertExists()
    }
}
