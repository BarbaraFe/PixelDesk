package com.pixeldesk.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pixeldesk.ui.theme.PixelDeskTheme
import org.junit.Rule
import org.junit.Test

class CreateTimerScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun valorInicialMostraOsMinutosPadrao() {
        composeTestRule.setContent {
            PixelDeskTheme {
                CreateTimerScreen(onBack = {}, onApply = {})
            }
        }

        // Padrão da tela: 0h 25min 0s.
        composeTestRule.onNodeWithText("00").assertExists() // horas
        composeTestRule.onNodeWithText("25").assertExists() // minutos
    }

    @Test
    fun tocarEmAplicarChamaOnApplyComADuracaoCorreta() {
        var appliedMillis: Long? = null

        composeTestRule.setContent {
            PixelDeskTheme {
                CreateTimerScreen(onBack = {}, onApply = { appliedMillis = it })
            }
        }

        // Valor padrão é 25 minutos -> 25 * 60_000 ms.
        composeTestRule.onNodeWithText("APLICAR").performClick()

        assert(appliedMillis == 25 * 60_000L) { "esperado ${25 * 60_000L}, obtido $appliedMillis" }
    }

    @Test
    fun ajustarMinutosComMaisEMenosAtualizaOValorMostrado() {
        composeTestRule.setContent {
            PixelDeskTheme {
                CreateTimerScreen(onBack = {}, onApply = {})
            }
        }

        // Dois "+" existem na tela (horas, minutos, segundos); pega o segundo, que é minutos.
        composeTestRule.onAllNodesWithText("+")[1].performClick()

        composeTestRule.onNodeWithText("26").assertExists()
    }

    @Test
    fun aplicarComDuracaoZeroFicaDesabilitado() {
        composeTestRule.setContent {
            PixelDeskTheme {
                CreateTimerScreen(onBack = {}, onApply = {})
            }
        }

        // Zera minutos (padrão 25, decrementa 25 vezes) e confirma que segue em 0h/0s.
        repeat(25) {
            composeTestRule.onAllNodesWithText("−")[1].performClick()
        }

        composeTestRule.onNodeWithText("APLICAR").assertIsNotEnabled()
    }

    @Test
    fun tocarEmVoltarChamaOnBack() {
        var backCalled = false

        composeTestRule.setContent {
            PixelDeskTheme {
                CreateTimerScreen(onBack = { backCalled = true }, onApply = {})
            }
        }

        composeTestRule.onNodeWithText("← DEFINIR TIMER").performClick()

        assert(backCalled) { "onBack deveria ter sido chamado" }
    }
}
