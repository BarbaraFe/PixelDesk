package com.pixeldesk.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pixeldesk.ui.theme.PixelDeskTheme
import org.junit.Rule
import org.junit.Test

class PermissionScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tocarEmPermitirChamaOnAllow() {
        var allowed = false

        composeTestRule.setContent {
            PixelDeskTheme {
                PermissionScreen(onAllow = { allowed = true }, onSkip = {})
            }
        }

        composeTestRule.onNodeWithText("PERMITIR").performClick()

        assert(allowed) { "onAllow deveria ter sido chamado" }
    }

    @Test
    fun tocarEmAgoraNaoChamaOnSkip() {
        var skipped = false

        composeTestRule.setContent {
            PixelDeskTheme {
                PermissionScreen(onAllow = {}, onSkip = { skipped = true })
            }
        }

        composeTestRule.onNodeWithText("AGORA NÃO").performClick()

        assert(skipped) { "onSkip deveria ter sido chamado" }
    }
}
