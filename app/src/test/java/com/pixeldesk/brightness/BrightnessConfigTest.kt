package com.pixeldesk.brightness

import com.pixeldesk.config.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class BrightnessConfigTest {

    @Test
    fun `brilho ativo e 100 por cento`() {
        assertEquals(1.0f, AppConfig.ACTIVE_BRIGHTNESS)
    }

    @Test
    fun `brilho de repouso e aproximadamente 8 por cento`() {
        assertEquals(0.08f, AppConfig.REST_BRIGHTNESS)
    }

    @Test
    fun `tempo ate o repouso e 30 segundos`() {
        assertEquals(30_000L, AppConfig.REST_AFTER_MS)
    }
}
