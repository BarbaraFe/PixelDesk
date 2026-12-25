package com.pixeldesk.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

class PixelClockTest {
    @get:Rule val compose = createComposeRule()

    @Test fun clockUsesAvailableWidthAndExposesTheFullTime() {
        compose.setContent { Box(Modifier.width(220.dp)) { PixelClock("23:59") } }
        compose.onNodeWithText("23:59").assertIsDisplayed().assertWidthIsEqualTo(220.dp)
    }
}
