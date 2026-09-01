package com.pixeldesk.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerControllerTest {

    @Test
    fun `iniciar timer de 25 minutos`() {
        val now = 0L
        val timer = TimerController.start(durationMillis = 25 * 60_000L, nowMillis = now, id = 1L)

        assertEquals(TimerStatus.RUNNING, timer.status)
        assertEquals(25 * 60_000L, timer.durationMillis)
        assertEquals(25 * 60_000L, timer.remainingMillis)
        assertEquals(25 * 60_000L, timer.endTimeMillis)
    }

    @Test
    fun `contagem regressiva 25 00 para 24 59 para 24 58`() {
        val now = 0L
        val started = TimerController.start(durationMillis = 25 * 60_000L, nowMillis = now)

        val afterOneSecond = TimerController.tick(started, nowMillis = now + 1_000L)
        assertEquals(24 * 60_000L + 59_000L, afterOneSecond.remainingMillis)
        assertEquals("24:59", formatTimerRemaining(afterOneSecond.remainingMillis))

        val afterTwoSeconds = TimerController.tick(started, nowMillis = now + 2_000L)
        assertEquals("24:58", formatTimerRemaining(afterTwoSeconds.remainingMillis))
    }

    @Test
    fun `pausar preserva o tempo restante e congela`() {
        val now = 0L
        val started = TimerController.start(durationMillis = 10 * 60_000L, nowMillis = now)

        val paused = TimerController.pause(started, nowMillis = now + 3 * 60_000L) // 3 min depois

        assertEquals(TimerStatus.PAUSED, paused.status)
        assertEquals(7 * 60_000L, paused.remainingMillis)
        assertEquals(null, paused.endTimeMillis)

        // Continua congelado mesmo se "tick" for chamado (não deve se mexer quando PAUSED).
        val stillPaused = TimerController.tick(paused, nowMillis = now + 8 * 60_000L)
        assertEquals(paused, stillPaused)
    }

    @Test
    fun `continuar retoma exatamente do tempo restante`() {
        val now = 0L
        val started = TimerController.start(durationMillis = 10 * 60_000L, nowMillis = now)
        val paused = TimerController.pause(started, nowMillis = now + 3 * 60_000L) // resta 7min

        val resumedAt = now + 5 * 60_000L // duas minutos depois de pausar
        val resumed = TimerController.resume(paused, nowMillis = resumedAt)

        assertEquals(TimerStatus.RUNNING, resumed.status)
        assertEquals(resumedAt + 7 * 60_000L, resumed.endTimeMillis)

        val oneSecondLater = TimerController.tick(resumed, nowMillis = resumedAt + 1_000L)
        assertEquals(7 * 60_000L - 1_000L, oneSecondLater.remainingMillis)
    }

    @Test
    fun `cancelar volta para IDLE limpo`() {
        val running = TimerController.start(durationMillis = 60_000L, nowMillis = 0L)
        val canceled = TimerController.cancel(running)

        assertEquals(TimerStatus.IDLE, canceled.status)
        assertEquals(0L, canceled.durationMillis)
        assertEquals(null, canceled.endTimeMillis)
    }

    @Test
    fun `chegar a zero finaliza o timer`() {
        val now = 0L
        val started = TimerController.start(durationMillis = 5_000L, nowMillis = now)

        val finished = TimerController.tick(started, nowMillis = now + 5_000L)

        assertEquals(TimerStatus.FINISHED, finished.status)
        assertEquals(0L, finished.remainingMillis)
    }

    @Test
    fun `passar do horario final tambem finaliza (restauracao apos app fechado)`() {
        // Simula: timer de 25min iniciado, app fechado, reaberto 30min depois.
        val now = 0L
        val started = TimerController.start(durationMillis = 25 * 60_000L, nowMillis = now)

        val reopenedAt = now + 30 * 60_000L
        val restored = TimerController.tick(started, nowMillis = reopenedAt)

        assertEquals(TimerStatus.FINISHED, restored.status)
    }

    @Test
    fun `restaurar apos app fechado calcula tempo restante correto`() {
        // Timer de 25min iniciado, app fechado, reaberto 8min depois -> deve restar 17min.
        val now = 0L
        val started = TimerController.start(durationMillis = 25 * 60_000L, nowMillis = now)

        val reopenedAt = now + 8 * 60_000L
        val restored = TimerController.tick(started, nowMillis = reopenedAt)

        assertEquals(TimerStatus.RUNNING, restored.status)
        assertEquals(17 * 60_000L, restored.remainingMillis)
        assertEquals("17:00", formatTimerRemaining(restored.remainingMillis))
    }

    @Test
    fun `dispensar um timer finalizado volta para IDLE`() {
        val finished = DeskTimer(status = TimerStatus.FINISHED, remainingMillis = 0L)
        val dismissed = TimerController.dismiss(finished)

        assertEquals(TimerStatus.IDLE, dismissed.status)
    }

    @Test
    fun `pausar um timer que nao esta RUNNING nao tem efeito`() {
        val idle = DeskTimer()
        assertEquals(idle, TimerController.pause(idle, nowMillis = 0L))

        val finished = DeskTimer(status = TimerStatus.FINISHED)
        assertEquals(finished, TimerController.pause(finished, nowMillis = 0L))
    }

    @Test
    fun `continuar um timer que nao esta PAUSED nao tem efeito`() {
        val idle = DeskTimer()
        assertEquals(idle, TimerController.resume(idle, nowMillis = 0L))
    }

    @Test
    fun `reiniciar um timer RUNNING volta para a duracao original, rodando`() {
        val now = 0L
        val started = TimerController.start(durationMillis = 10 * 60_000L, nowMillis = now, id = 7L)
        val advanced = TimerController.tick(started, nowMillis = now + 4 * 60_000L) // restam 6min

        val restarted = TimerController.restart(advanced, nowMillis = now + 4 * 60_000L)

        assertEquals(TimerStatus.RUNNING, restarted.status)
        assertEquals(10 * 60_000L, restarted.remainingMillis)
        assertEquals(10 * 60_000L, restarted.durationMillis)
        assertEquals(7L, restarted.id)
    }

    @Test
    fun `reiniciar um timer PAUSED tambem volta a rodar do zero`() {
        val now = 0L
        val started = TimerController.start(durationMillis = 5 * 60_000L, nowMillis = now)
        val paused = TimerController.pause(started, nowMillis = now + 2 * 60_000L)

        val restarted = TimerController.restart(paused, nowMillis = now + 3 * 60_000L)

        assertEquals(TimerStatus.RUNNING, restarted.status)
        assertEquals(5 * 60_000L, restarted.remainingMillis)
    }

    @Test
    fun `reiniciar um timer IDLE nao tem efeito`() {
        val idle = DeskTimer()
        assertEquals(idle, TimerController.restart(idle, nowMillis = 0L))
    }

    @Test
    fun `aplicar duracao definida em horas minutos e segundos inicia corretamente`() {
        // Simula o fluxo da tela DEFINIR TIMER: 0h 25min 30s -> APLICAR.
        val totalMillis = (0 * 3_600L + 25 * 60L + 30L) * 1_000L
        val now = 0L

        val started = TimerController.start(durationMillis = totalMillis, nowMillis = now)

        assertEquals(TimerStatus.RUNNING, started.status)
        assertEquals("25:30", formatTimerRemaining(started.remainingMillis))
    }

    @Test
    fun `aplicar timer com horas conta corretamente`() {
        // 1h 05min 09s
        val totalMillis = (1 * 3_600L + 5 * 60L + 9L) * 1_000L
        val started = TimerController.start(durationMillis = totalMillis, nowMillis = 0L)

        assertEquals("1:05:09", formatTimerRemaining(started.remainingMillis))
    }
}
