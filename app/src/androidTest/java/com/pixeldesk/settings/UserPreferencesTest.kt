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

/**
 * Testes instrumentados: rodam em um dispositivo/emulador real e usam o DataStore de
 * verdade (arquivo em disco), então cobrem persistência de fato — não apenas em memória.
 */
@RunWith(AndroidJUnit4::class)
class UserPreferencesTest {

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun configuracaoInicialEstaDentroDosLimitesEsperados() = runBlocking {
        val preferences = UserPreferences(context())

        val initial = preferences.settings.first()

        assertTrue(initial.activeBrightness in 0.10f..1.0f)
        assertTrue(initial.restBrightness in 0.01f..0.30f)
        assertTrue(initial.restAfterMs > 0)
    }

    @Test
    fun alterarBrilhoAtivoParaOitentaPorCentoESalvoCorretamente() = runBlocking {
        val preferences = UserPreferences(context())

        preferences.setActiveBrightness(0.8f)

        assertEquals(0.8f, preferences.settings.first().activeBrightness, 0.001f)
    }

    @Test
    fun configuracoesPersistemAoSimularFecharEReabrirOApp() = runBlocking {
        // Primeira "sessão": salva as configurações.
        val firstSession = UserPreferences(context())
        firstSession.setActiveBrightness(0.8f)
        firstSession.setRestBrightness(0.05f)
        firstSession.setRestAfterMs(60_000L)
        firstSession.setNightModeEnabled(true)

        // Segunda "sessão": nova instância, mesmo Context/arquivo em disco — equivalente
        // a fechar e reabrir o app, ou recriar a Activity.
        val secondSession = UserPreferences(context())
        val settings = secondSession.settings.first()

        assertEquals(0.8f, settings.activeBrightness, 0.001f)
        assertEquals(0.05f, settings.restBrightness, 0.001f)
        assertEquals(60_000L, settings.restAfterMs)
        assertEquals(true, settings.nightModeEnabled)
    }
}
