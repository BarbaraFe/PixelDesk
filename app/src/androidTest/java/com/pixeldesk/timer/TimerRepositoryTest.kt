package com.pixeldesk.timer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimerRepositoryTest {

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `timer rodando e salvo e restaurado com o horario final intacto`() = runBlocking {
        val repository = TimerRepository(context())
        val running = TimerController.start(durationMillis = 25 * 60_000L, nowMillis = 1_000_000L, id = 42L)

        repository.save(running)
        val loaded = repository.timer.first()

        assertEquals(running, loaded)
    }

    @Test
    fun `fechar e reabrir o app calcula o tempo restante correto`() = runBlocking {
        // Simula exatamente o cenário do requisito: timer de 25min iniciado, "app fechado"
        // (nova instância do repositório, mesmo Context) e reaberto 8min depois.
        val firstSession = TimerRepository(context())
        val startedAt = 0L
        val started = TimerController.start(durationMillis = 25 * 60_000L, nowMillis = startedAt)
        firstSession.save(started)

        val secondSession = TimerRepository(context())
        val stored = secondSession.timer.first()
        val reopenedAt = startedAt + 8 * 60_000L
        val restored = TimerController.tick(stored, nowMillis = reopenedAt)

        assertEquals(TimerStatus.RUNNING, restored.status)
        assertEquals(17 * 60_000L, restored.remainingMillis)
    }

    @Test
    fun `timer pausado persiste o tempo restante congelado`() = runBlocking {
        val repository = TimerRepository(context())
        val started = TimerController.start(durationMillis = 10 * 60_000L, nowMillis = 0L)
        val paused = TimerController.pause(started, nowMillis = 3 * 60_000L)

        repository.save(paused)
        val loaded = repository.timer.first()

        assertEquals(TimerStatus.PAUSED, loaded.status)
        assertEquals(7 * 60_000L, loaded.remainingMillis)
        assertEquals(null, loaded.endTimeMillis)
    }

    @Test
    fun `cancelar e salvar restaura para IDLE`() = runBlocking {
        val repository = TimerRepository(context())
        val running = TimerController.start(durationMillis = 60_000L, nowMillis = 0L)
        repository.save(running)

        repository.save(TimerController.cancel(running))
        val loaded = repository.timer.first()

        assertEquals(TimerStatus.IDLE, loaded.status)
    }
}
