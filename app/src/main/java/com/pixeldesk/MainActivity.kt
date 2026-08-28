package com.pixeldesk

import android.Manifest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.ui.Dashboard
import com.pixeldesk.ui.AgendaScreen
import com.pixeldesk.ui.PermissionScreen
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
                var showAgenda by remember { mutableStateOf(false) }
                var hasCalendarPermission by remember { mutableStateOf(viewModel.hasCalendarPermission()) }
                var permissionSkipped by remember { mutableStateOf(hasCalendarPermission) }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasCalendarPermission = granted
                    permissionSkipped = true
                    if (granted) viewModel.refreshCalendar()
                }

                LaunchedEffect(hasCalendarPermission) {
                    if (hasCalendarPermission) viewModel.refreshCalendar()
                }

                if (!hasCalendarPermission && !permissionSkipped) {
                    PermissionScreen(
                        onAllow = { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) },
                        onSkip = { permissionSkipped = true }
                    )
                } else if (showSettings) {
                    SettingsScreen(
                        settings = uiState.settings,
                        onBack = { showSettings = false },
                        onActiveBrightnessChange = viewModel::setActiveBrightness,
                        onRestBrightnessChange = viewModel::setRestBrightness,
                        onRestAfterMsChange = viewModel::setRestAfterMs,
                        onNightModeChange = viewModel::setNightModeEnabled
                    )
                } else if (showAgenda) {
                    AgendaScreen(
                        events = uiState.calendarEvents,
                        onBack = { showAgenda = false }
                    )
                } else {
                    Dashboard(
                        state = uiState.deviceState,
                        brightnessPercent = uiState.brightnessPercent,
                        onInteraction = viewModel::onInteraction,
                        events = uiState.calendarEvents,
                        onOpenSettings = { showSettings = true },
                        onOpenAgenda = {
                            if (hasCalendarPermission) {
                                viewModel.refreshCalendar()
                                showAgenda = true
                            } else {
                                permissionSkipped = false
                            }
                        }
                    )
                }
            }
        }
    }
}
