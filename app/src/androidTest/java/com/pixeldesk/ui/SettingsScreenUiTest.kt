package com.pixeldesk.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pixeldesk.settings.UserSettings
import com.pixeldesk.ui.theme.PixelDeskTheme
import org.junit.Rule
import org.junit.Test

class SettingsScreenUiTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Test fun mostraOsValoresAtuaisDeConfiguracao() {
        composeTestRule.setContent { PixelDeskTheme { SettingsScreen(UserSettings(0.8f, 0.05f, 30_000L, false), {}, {}, {}, {}, {}) } }
        composeTestRule.onNodeWithText("80%").assertExists()
        composeTestRule.onNodeWithText("5%").assertExists()
        composeTestRule.onNodeWithText("30 segundos").assertExists()
        composeTestRule.onNodeWithText("DESLIGADO").assertExists()
    }

    @Test fun tocarEmTempoDeRepousoAvancaParaProximaOpcao() {
        var value: Long? = null
        composeTestRule.setContent { PixelDeskTheme { SettingsScreen(UserSettings(restAfterMs = 30_000L), {}, {}, {}, { value = it }, {}) } }
        composeTestRule.onNodeWithText("30 segundos").performClick()
        assert(value == 60_000L)
    }

    @Test fun tocarEmModoNoturnoAlternaOValor() {
        var value: Boolean? = null
        composeTestRule.setContent { PixelDeskTheme { SettingsScreen(UserSettings(), {}, {}, {}, {}, { value = it }) } }
        composeTestRule.onNodeWithText("DESLIGADO").performClick()
        assert(value == true)
    }

    @Test fun tocarEmVoltarChamaOnBack() {
        var called = false
        composeTestRule.setContent { PixelDeskTheme { SettingsScreen(UserSettings(), { called = true }, {}, {}, {}, {}) } }
        composeTestRule.onNodeWithText("← CONFIGURAÇÕES").performClick()
        assert(called)
    }
}
