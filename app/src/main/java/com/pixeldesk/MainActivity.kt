package com.pixeldesk

import android.Manifest
import android.content.pm.ActivityInfo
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.settings.OrientationMode
import com.pixeldesk.ui.AgendaScreen
import com.pixeldesk.ui.CreateTimerScreen
import com.pixeldesk.ui.Dashboard
import com.pixeldesk.ui.PermissionScreen
import com.pixeldesk.ui.PixelDeskViewModel
import com.pixeldesk.ui.SettingsScreen
import com.pixeldesk.ui.theme.PixelDeskTheme

/**
 * Única Activity do PixelDesk.
 *
 * A orquestração de brilho/inatividade/preferências/calendário/clima/timer/mídia vive em
 * [PixelDeskViewModel] (sobrevive à recriação da Activity). Esta classe continua com
 * responsabilidades bem pontuais: preparar a Window (tela sempre ligada +
 * BrightnessController — preservado desde a 0.1), registrar o launcher de permissão do
 * calendário, aplicar a orientação configurada e decidir qual tela mostrar. O acesso a
 * mídia (0.6) não usa launcher de permissão — é um acesso especial concedido via
 * Ajustes do sistema, aberto por [android.content.Intent] direto (ver `requestMediaAccessIntent`).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mantém a tela ligada enquanto o PixelDesk estiver em primeiro plano (preservado da 0.1/0.2).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Preservado desde a 0.1: o brilho é controlado só no nível desta Window, nunca
        // no brilho global do Android.
        val brightnessController = BrightnessController(window)

        setContent {
            PixelDeskTheme {
                val viewModel: PixelDeskViewModel = viewModel()

                LaunchedEffect(viewModel) {
                    viewModel.attachWindow(brightnessController)
                }

                // Mecanismo oficial de permissão do Android — este launcher só dispara o
                // diálogo do sistema; a decisão é sempre da usuária.
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    viewModel.onCalendarPermissionResult(granted)
                    viewModel.markCalendarPermissionRequested()
                }

                // Atualiza calendário/clima/timer quando o app volta ao foreground, sem
                // depender de fechar/abrir o app (preservado da 0.3/0.4).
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

                // Aplica a orientação configurada (novo na 0.5). O manifest declara
                // configChanges para orientação/tamanho de tela, então isso NÃO recria a
                // Activity — apenas gira a janela; o Compose recompõe sozinho ao detectar
                // a mudança via LocalConfiguration dentro de Dashboard.kt.
                LaunchedEffect(uiState.settings.orientationMode) {
                    requestedOrientation = when (uiState.settings.orientationMode) {
                        OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                        OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    }
                }

                var showSettings by remember { mutableStateOf(false) }
                var showAgenda by remember { mutableStateOf(false) }
                var showCreateTimer by remember { mutableStateOf(false) }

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
                            mediaAccessGranted = uiState.mediaAccessGranted,
                            onBack = { showSettings = false },
                            onActiveBrightnessChange = viewModel::setActiveBrightness,
                            onRestBrightnessChange = viewModel::setRestBrightness,
                            onRestAfterMsChange = viewModel::setRestAfterMs,
                            onNightModeChange = viewModel::setNightModeEnabled,
                            onRequestCalendarPermission = {
                                permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onWeatherCityChange = viewModel::setWeatherCity,
                            onWeatherUpdateIntervalChange = viewModel::setWeatherUpdateInterval,
                            onOrientationModeChange = viewModel::setOrientationMode,
                            onRequestMediaAccess = {
                                startActivity(viewModel.requestMediaAccessIntent())
                            }
                        )
                    }

                    showAgenda -> {
                        AgendaScreen(
                            events = uiState.todayEvents,
                            onBack = { showAgenda = false }
                        )
                    }

                    showCreateTimer -> {
                        CreateTimerScreen(
                            onBack = { showCreateTimer = false },
                            onApply = { durationMillis ->
                                viewModel.startTimer(durationMillis)
                                showCreateTimer = false
                            }
                        )
                    }

                    else -> {
                        Dashboard(
                            state = uiState.deviceState,
                            todayEvents = uiState.todayEvents,
                            calendarPermissionGranted = uiState.calendarPermissionGranted,
                            weather = uiState.weather,
                            timer = uiState.timer,
                            media = uiState.media,
                            onInteraction = { viewModel.onInteraction() },
                            onOpenSettings = { showSettings = true },
                            onOpenAgenda = { showAgenda = true },
                            onRefreshWeather = { viewModel.refreshWeatherManually() },
                            onCreateTimer = { showCreateTimer = true },
                            onPauseTimer = { viewModel.pauseTimer() },
                            onResumeTimer = { viewModel.resumeTimer() },
                            onRestartTimer = { viewModel.restartTimer() },
                            onCancelTimer = { viewModel.cancelTimer() },
                            onDismissTimer = { viewModel.dismissTimer() },
                            onMediaPlayPause = { viewModel.onMediaPlayPause() },
                            onMediaNext = { viewModel.onMediaNext() },
                            onMediaPrevious = { viewModel.onMediaPrevious() },
                            onOpenMediaSource = { viewModel.openMediaSource() }
                        )
                    }
                }
            }
        }
    }
}
