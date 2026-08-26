package com.pixeldesk.brightness

import android.view.Window
import android.view.WindowManager

/**
 * Controla o brilho exclusivamente através de [WindowManager.LayoutParams.screenBrightness],
 * ou seja, apenas para a Window desta Activity.
 *
 * Isso é intencional e importante: esse valor NUNCA altera o brilho global do sistema
 * Android (Settings.System.SCREEN_BRIGHTNESS). Assim que o PixelDesk é fechado ou vai
 * para segundo plano, o Android volta a usar o brilho normal automaticamente — não é
 * preciso "restaurar" nada manualmente, e nenhuma permissão especial (como
 * WRITE_SETTINGS) é necessária.
 */
class BrightnessController(private val window: Window) {

    /**
     * Define o brilho da janela.
     * @param value valor entre 0.0f (mínimo) e 1.0f (máximo).
     */
    fun setBrightness(value: Float) {
        val clamped = value.coerceIn(0.01f, 1.0f)
        val layoutParams: WindowManager.LayoutParams = window.attributes
        layoutParams.screenBrightness = clamped
        window.attributes = layoutParams
    }
}
