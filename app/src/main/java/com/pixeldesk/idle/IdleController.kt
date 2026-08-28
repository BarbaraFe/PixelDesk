package com.pixeldesk.idle

import com.pixeldesk.state.DeviceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Controla a transição entre os estados [DeviceState.ATIVO] e [DeviceState.REPOUSO]
 * com base em inatividade do usuário.
 *
 * Regras:
 * - Começa em ATIVO.
 * - Toda chamada a [onInteraction] volta o estado para ATIVO e reinicia a contagem.
 * - Depois de [restAfterMs] sem nenhuma interação, o estado muda para REPOUSO.
 *
 * Esta classe não sabe nada sobre UI, brilho ou Android — só gerencia o estado,
 * o que a torna simples de testar isoladamente (ver IdleControllerTest).
 */
class IdleController(
    private val scope: CoroutineScope,
    initialRestAfterMs: Long
) {
    private val _state = MutableStateFlow(DeviceState.ATIVO)
    val state: StateFlow<DeviceState> = _state

    var restAfterMs: Long = initialRestAfterMs
        private set

    private var idleJob: Job? = null

    init {
        scheduleRestTransition()
    }

    /** Deve ser chamado a cada interação do usuário (toque, swipe, etc.). */
    fun onInteraction() {
        _state.value = DeviceState.ATIVO
        scheduleRestTransition()
    }

    fun updateRestAfterMs(newRestAfterMs: Long) {
        if (restAfterMs == newRestAfterMs) return
        restAfterMs = newRestAfterMs
        if (_state.value == DeviceState.ATIVO) {
            scheduleRestTransition()
        }
    }

    private fun scheduleRestTransition() {
        idleJob?.cancel()
        idleJob = scope.launch {
            delay(restAfterMs)
            _state.value = DeviceState.REPOUSO
        }
    }

    /** Cancela o job de inatividade pendente. Chamar ao destruir a Activity. */
    fun stop() {
        idleJob?.cancel()
    }
}
