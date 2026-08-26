package com.pixeldesk.idle

import com.pixeldesk.state.DeviceState
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class IdleControllerTest {

    private val restAfterMs = 30_000L

    @Test
    fun `estado inicial e ATIVO`() = runTest {
        val controller = IdleController(scope = this, initialRestAfterMs = restAfterMs)

        assertEquals(DeviceState.ATIVO, controller.state.value)

        controller.stop()
    }

    @Test
    fun `apos 30 segundos sem interacao o estado muda para REPOUSO`() = runTest {
        val controller = IdleController(scope = this, initialRestAfterMs = restAfterMs)

        advanceTimeBy(restAfterMs + 100)
        runCurrent()

        assertEquals(DeviceState.REPOUSO, controller.state.value)

        controller.stop()
    }

    @Test
    fun `interacao volta o estado para ATIVO`() = runTest {
        val controller = IdleController(scope = this, initialRestAfterMs = restAfterMs)

        advanceTimeBy(restAfterMs + 100)
        runCurrent()
        assertEquals(DeviceState.REPOUSO, controller.state.value)

        controller.onInteraction()

        assertEquals(DeviceState.ATIVO, controller.state.value)

        controller.stop()
    }

    @Test
    fun `interacao reinicia o contador de inatividade`() = runTest {
        val controller = IdleController(scope = this, initialRestAfterMs = restAfterMs)

        // Passa 20s, interage, e passa mais 20s: como o contador foi reiniciado,
        // ainda não devem ter se passado 30s desde a última interação.
        advanceTimeBy(20_000L)
        runCurrent()
        controller.onInteraction()

        advanceTimeBy(20_000L)
        runCurrent()
        assertEquals(
            "20s + 20s após reinício não deveria completar um novo ciclo de 30s",
            DeviceState.ATIVO,
            controller.state.value
        )

        // Passando o restante do tempo, agora sim deve entrar em REPOUSO.
        advanceTimeBy(10_100L)
        runCurrent()
        assertEquals(DeviceState.REPOUSO, controller.state.value)

        controller.stop()
    }

    @Test
    fun `alterar o tempo de repouso vale imediatamente quando ATIVO`() = runTest {
        val controller = IdleController(scope = this, initialRestAfterMs = restAfterMs)

        controller.updateRestAfterMs(10_000L)

        advanceTimeBy(10_100L)
        runCurrent()

        assertEquals(DeviceState.REPOUSO, controller.state.value)
        controller.stop()
    }

    @Test
    fun `alterar o tempo de repouso nao afeta um dispositivo ja em REPOUSO`() = runTest {
        val controller = IdleController(scope = this, initialRestAfterMs = restAfterMs)

        advanceTimeBy(restAfterMs + 100)
        runCurrent()
        controller.updateRestAfterMs(5_000L)

        assertEquals(DeviceState.REPOUSO, controller.state.value)
        controller.stop()
    }
}
