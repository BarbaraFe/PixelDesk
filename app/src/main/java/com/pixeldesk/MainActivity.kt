package com.pixeldesk

import android.Manifest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.ui.AgendaScreen
import com.pixeldesk.ui.Dashboard
import com.pixeldesk.ui.PermissionScreen
import com.pixeldesk.ui.PixelDeskViewModel
import com.pixeldesk.ui.SettingsScreen
import com.pixeldesk.ui.theme.PixelDeskTheme

/**
 * Única Activity do PixelDesk.
 *
 * A orquestração de brilho/inatividade/preferências/calendário vive em
 * [PixelDeskViewModel] (sobrevive à recriação da Activity). Esta classe continua com
 * responsabilidades bem pontuais: preparar a Window (tela sempre ligada +
 * BrightnessController — preservado da 0.1/0.2), registrar o launcher de permissão do
 * calendário (novo na 0.3) e decidir qual tela mostrar.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mantém a tela ligada enquanto o PixelDesk estiver em primeiro plano (preservado da 0.1/0.2).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Preservado da 0.1/0.2: o brilho é controlado só no nível desta Window, nunca
        // no brilho global do Android. A integração com o calendário não mexe nisso.
        val brightnessController = BrightnessController(window)

        setContent {
            PixelDeskTheme {
                val viewModel: PixelDeskViewModel = viewModel()

                LaunchedEffect(viewModel) {
                    viewModel.attachWindow(brightnessController)
                }

                // Mecanismo oficial de permissão do Android (requisito 1) — este launcher
                // só dispara o diálogo do sistema; a decisão é sempre da usuária.
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    viewModel.onCalendarPermissionResult(granted)
                    viewModel.markCalendarPermissionRequested()
                }

                // Atualiza a agenda quando o app volta ao foreground (requisito 11), sem
                // depender de fechar/abrir o app.
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, viewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) {
                            viewModel.onResumeFromForeground()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                var showSettings by remember { mutableStateOf(false) }
                var showAgenda by remember { mutableStateOf(false) }

                val showPermissionPrompt =
                    !uiState.calendarPermissionGranted && !uiState.settings.calendarPermissionRequested

                when {
                    showPermissionPrompt -> {
                        PermissionScreen(
                            onAllow = {
                                permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onSkip = {
                                viewModel.markCalendarPermissionRequested()
                            }
                        )
                    }

                    showSettings -> {
                        SettingsScreen(
                            settings = uiState.settings,
                            calendarPermissionGranted = uiState.calendarPermissionGranted,
                            onBack = { showSettings = false },
                            onActiveBrightnessChange = viewModel::setActiveBrightness,
                            onRestBrightnessChange = viewModel::setRestBrightness,
                            onRestAfterMsChange = viewModel::setRestAfterMs,
                            onNightModeChange = viewModel::setNightModeEnabled,
                            onRequestCalendarPermission = {
                                permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onWeatherCityChange = viewModel::setWeatherCity,
                            onWeatherUpdateIntervalChange = viewModel::setWeatherUpdateInterval
                        )
                    }

                    showAgenda -> {
                        AgendaScreen(
                            events = uiState.todayEvents,
                            onBack = { showAgenda = false }
                        )
                    }

                    else -> {
                        Dashboard(
                            state = uiState.deviceState,
                            todayEvents = uiState.todayEvents,
                            calendarPermissionGranted = uiState.calendarPermissionGranted,
                            weather = uiState.weather,
                            onInteraction = { viewModel.onInteraction() },
                            onOpenSettings = { showSettings = true },
                            onOpenAgenda = { showAgenda = true },
                            onRefreshWeather = { viewModel.refreshWeatherManually() }
                        )
                    }
                }
            }
        }
    }
}
