package com.pixeldesk.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesTest {
    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test fun configuracaoInicialEstaDentroDosLimitesEsperados() = runBlocking {
        val settings = UserPreferences(context()).settings.first()
        assertTrue(settings.activeBrightness in 0.10f..1.0f)
        assertTrue(settings.restBrightness in 0.01f..0.30f)
        assertTrue(settings.restAfterMs > 0)
    }

    @Test fun alterarBrilhoAtivoParaOitentaPorCentoESalvoCorretamente() = runBlocking {
        val preferences = UserPreferences(context())
        preferences.setActiveBrightness(0.8f)
        assertEquals(0.8f, preferences.settings.first().activeBrightness)
    }

    @Test fun configuracoesPersistemAoSimularFecharEReabrirOApp() = runBlocking {
        UserPreferences(context()).apply {
            setActiveBrightness(0.8f)
            setRestBrightness(0.05f)
            setRestAfterMs(60_000L)
            setNightModeEnabled(true)
        }
        val settings = UserPreferences(context()).settings.first()
        assertEquals(0.8f, settings.activeBrightness)
        assertEquals(0.05f, settings.restBrightness)
        assertEquals(60_000L, settings.restAfterMs)
        assertEquals(true, settings.nightModeEnabled)
    }
}
