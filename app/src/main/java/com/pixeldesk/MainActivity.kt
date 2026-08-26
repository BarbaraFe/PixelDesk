package com.pixeldesk

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.ui.Dashboard
import com.pixeldesk.ui.PixelDeskViewModel
import com.pixeldesk.ui.SettingsScreen
import com.pixeldesk.ui.theme.PixelDeskTheme

/**
 * Única Activity do PixelDesk.
 */
class MainActivity : ComponentActivity() {

    private lateinit var brightnessController: BrightnessController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        brightnessController = BrightnessController(window)

        setContent {
            PixelDeskTheme {
                val viewModel: PixelDeskViewModel = viewModel()
                LaunchedEffect(viewModel) {
                    viewModel.attachWindow(brightnessController)
                }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                var showSettings by remember { mutableStateOf(false) }

                if (showSettings) {
                    SettingsScreen(
                        settings = uiState.settings,
                        onBack = { showSettings = false },
                        onActiveBrightnessChange = viewModel::setActiveBrightness,
                        onRestBrightnessChange = viewModel::setRestBrightness,
                        onRestAfterMsChange = viewModel::setRestAfterMs,
                        onNightModeChange = viewModel::setNightModeEnabled
                    )
                } else {
                    Dashboard(
                        state = uiState.deviceState,
                        brightnessPercent = uiState.brightnessPercent,
                        onInteraction = viewModel::onInteraction,
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }
}
