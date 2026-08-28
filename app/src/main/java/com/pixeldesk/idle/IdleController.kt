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
 * - [restAfterMs] pode ser alterado em tempo de execução via [updateRestAfterMs]
 *   (necessário na 0.2, já que esse valor passou a ser configurável pela usuária).
 *
 * Esta classe não sabe nada sobre UI, brilho, Android ou de onde vem a configuração —
 * só gerencia o estado, o que a torna simples de testar isoladamente (ver
 * IdleControllerTest).
 */
class IdleController(
    private val scope: CoroutineScope,
    initialRestAfterMs: Long
) {
    private val _state = MutableStateFlow(DeviceState.ATIVO)
    val state: StateFlow<DeviceState> = _state

    /** Tempo de inatividade atual usado para entrar em REPOUSO. */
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

    /**
     * Atualiza o tempo de inatividade. Se o dispositivo estiver ATIVO no momento, a
     * contagem é reiniciada com o novo valor — alterar essa configuração já conta,
     * na prática, como uma interação da usuária.
     */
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
