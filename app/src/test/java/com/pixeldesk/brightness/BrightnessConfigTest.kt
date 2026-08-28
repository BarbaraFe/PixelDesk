package com.pixeldesk.brightness

import com.pixeldesk.config.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class BrightnessConfigTest {

    @Test
    fun `brilho ativo padrao e 100 por cento`() {
        assertEquals(1.0f, AppConfig.DEFAULT_ACTIVE_BRIGHTNESS)
    }

    @Test
    fun `brilho de repouso padrao e aproximadamente 8 por cento`() {
        assertEquals(0.08f, AppConfig.DEFAULT_REST_BRIGHTNESS)
    }

    @Test
    fun `tempo padrao ate o repouso e 30 segundos`() {
        assertEquals(30_000L, AppConfig.DEFAULT_REST_AFTER_MS)
    }

    @Test
    fun `modo noturno vem desligado por padrao`() {
        val settings = com.pixeldesk.settings.UserSettings()
        assertEquals(false, settings.nightModeEnabled)
    }

    @Test
    fun `limites de brilho ativo sao 10 e 100 por cento`() {
        assertEquals(0.10f, AppConfig.MIN_ACTIVE_BRIGHTNESS)
        assertEquals(1.0f, AppConfig.MAX_ACTIVE_BRIGHTNESS)
    }

    @Test
    fun `limites de brilho de repouso sao 1 e 30 por cento`() {
        assertEquals(0.01f, AppConfig.MIN_REST_BRIGHTNESS)
        assertEquals(0.30f, AppConfig.MAX_REST_BRIGHTNESS)
    }
}
