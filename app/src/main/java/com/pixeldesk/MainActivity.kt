package com.pixeldesk

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.config.AppConfig
import com.pixeldesk.idle.IdleController
import com.pixeldesk.state.DeviceState
import com.pixeldesk.ui.Dashboard
import com.pixeldesk.ui.theme.PixelDeskTheme

/**
 * Única Activity do PixelDesk 0.1.
 *
 * Responsabilidades desta classe: ligar os componentes (brilho, inatividade, UI) e nada
 * além disso. A lógica de cada parte vive em suas próprias classes:
 * - [BrightnessController]: brilho da janela.
 * - [IdleController]: estado ATIVO/REPOUSO por inatividade.
 * - [com.pixeldesk.ui.Dashboard]: composable com a interface visual.
 */
class MainActivity : ComponentActivity() {

    private lateinit var brightnessController: BrightnessController
    private lateinit var idleController: IdleController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mantém a tela ligada enquanto o PixelDesk estiver em primeiro plano (requisito 12).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        brightnessController = BrightnessController(window)
        idleController = IdleController(
            scope = lifecycleScope,
            restAfterMs = AppConfig.REST_AFTER_MS
        )

        // Estado inicial ao abrir o app: ATIVO com brilho máximo (requisito 8).
        brightnessController.setBrightness(AppConfig.ACTIVE_BRIGHTNESS)

        setContent {
            PixelDeskTheme {
                val deviceState by idleController.state.collectAsStateWithLifecycle()

                var brightnessPercent by remember {
                    mutableIntStateOf((AppConfig.ACTIVE_BRIGHTNESS * 100).toInt())
                }

                // Sempre que o estado muda (ATIVO <-> REPOUSO), ajusta o brilho da janela.
                LaunchedEffect(deviceState) {
                    val brightnessValue = when (deviceState) {
                        DeviceState.ATIVO -> AppConfig.ACTIVE_BRIGHTNESS
                        DeviceState.REPOUSO -> AppConfig.REST_BRIGHTNESS
                    }
                    brightnessController.setBrightness(brightnessValue)
                    brightnessPercent = (brightnessValue * 100).toInt()
                }

                Dashboard(
                    state = deviceState,
                    brightnessPercent = brightnessPercent,
                    onInteraction = { idleController.onInteraction() }
                )
            }
        }
    }

    override fun onDestroy() {
        idleController.stop()
        super.onDestroy()
        // Nenhuma limpeza de brilho é necessária aqui: o valor ajustado via
        // WindowManager.LayoutParams pertence só a esta Window. Assim que a Activity é
        // destruída, o Android volta a usar o brilho global normalmente por conta própria.
    }
}
