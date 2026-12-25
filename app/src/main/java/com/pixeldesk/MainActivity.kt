package com.pixeldesk

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.pixeldesk.spotify.SpotifyAuthState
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
 * calendário, aplicar a orientação configurada, receber o retorno do login do Spotify
 * (deep link — 0.6 FIX, substitui por completo o NotificationListenerService da 0.6
 * original) e decidir qual tela mostrar.
 */
class MainActivity : ComponentActivity() {

    private lateinit var viewModelRef: PixelDeskViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mantém a tela ligada enquanto o PixelDesk estiver em primeiro plano (preservado da 0.1/0.2).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Preservado desde a 0.1: o brilho é controlado só no nível desta Window, nunca
        // no brilho global do Android.
        val brightnessController = BrightnessController(window)

        setContent {
            val viewModel: PixelDeskViewModel = viewModel()
            PixelDeskTheme(light = viewModel.light) {
                viewModelRef = viewModel

                LaunchedEffect(viewModel) {
                    viewModel.attachWindow(brightnessController)
                    // Se a Activity foi aberta a partir do deep link do Spotify (ex.: app
                    // estava fechado durante o login), processa aqui também.
                    intent?.data?.let { uri ->
                        intent.data = null
                        viewModel.handleSpotifyRedirect(uri)
                    }
                }

                // Mecanismo oficial de permissão do Android — este launcher só dispara o
                // diálogo do sistema; a decisão é sempre da usuária.
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    viewModel.onCalendarPermissionResult(granted)
                    viewModel.markCalendarPermissionRequested()
                }

                // Atualiza calendário/clima/timer/mídia quando o app volta ao foreground,
                // sem depender de fechar/abrir o app (preservado da 0.3/0.4).
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, viewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) {
                            viewModel.onResumeFromForeground()
                        } else if (event == Lifecycle.Event.ON_STOP) {
                            viewModel.onBackground()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Aplica a orientação configurada. O manifest declara configChanges para
                // orientação/tamanho de tela, então isso NÃO recria a Activity — apenas
                // gira a janela; o Compose recompõe sozinho via LocalConfiguration em
                // Dashboard.kt. Preservado da 0.5: girar não afeta timer nem mídia.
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

                var awaitingSpotify by remember { mutableStateOf(false) }
                LaunchedEffect(uiState.spotifyAuthState) {
                    if (awaitingSpotify && uiState.spotifyAuthState == SpotifyAuthState.CONNECTED) {
                        awaitingSpotify = false
                        showSettings = false
                        viewModel.onInteraction()
                    }
                }

                val showPermissionPrompt =
                    !uiState.calendarPermissionGranted && !uiState.settings.calendarPermissionRequested

                val fullPanel = viewModel.immersive && !showSettings && !showAgenda &&
                    !showCreateTimer && !showPermissionPrompt
                LaunchedEffect(fullPanel, viewModel.light) {
                    val bars = WindowCompat.getInsetsController(window, window.decorView)
                    bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    bars.isAppearanceLightStatusBars = viewModel.light
                    bars.isAppearanceLightNavigationBars = viewModel.light
                    if (fullPanel) bars.hide(WindowInsetsCompat.Type.systemBars())
                    else bars.show(WindowInsetsCompat.Type.systemBars())
                }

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
                            light = viewModel.light,
                            onTheme = viewModel::changeTheme,
                            mascotEnabled = viewModel.mascotEnabled,
                            onMascot = viewModel::changeMascot,
                            immersive = viewModel.immersive,
                            onImmersive = viewModel::changeImmersive,
                            calendars = viewModel.sources,
                            selection = viewModel.selection,
                            onSelect = viewModel::chooseSources,
                            settings = uiState.settings,
                            calendarPermissionGranted = uiState.calendarPermissionGranted,
                            spotifyAuthState = uiState.spotifyAuthState,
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
                            onConnectSpotify = {
                                val url = viewModel.connectSpotify()
                                if (url != null) {
                                    awaitingSpotify = true
                                    try {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (_: android.content.ActivityNotFoundException) {
                                        awaitingSpotify = false
                                        viewModel.disconnectSpotify()
                                        android.widget.Toast.makeText(this@MainActivity,
                                            "Abra o login com um navegador instalado.", android.widget.Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onDisconnectSpotify = { viewModel.disconnectSpotify() }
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
                            mascotEnabled = viewModel.mascotEnabled,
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

    /**
     * Chamado quando a Activity JÁ está em memória e recebe um novo Intent (caso comum:
     * o app estava aberto em background durante o login do Spotify no navegador). Sem
     * isso, apenas o caminho de `onCreate` cobriria o retorno do deep link.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { uri ->
            if (::viewModelRef.isInitialized) {
                intent.data = null
                viewModelRef.handleSpotifyRedirect(uri)
            }
        }
    }
}
