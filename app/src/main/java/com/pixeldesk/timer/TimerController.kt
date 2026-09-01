package com.pixeldesk.timer

/**
 * Lógica pura de transição de estados do timer.
 *
 * Nenhuma função aqui usa um "contador" que decrementa sozinho — toda passagem de tempo
 * é resolvida comparando [DeskTimer.endTimeMillis] com um `nowMillis` informado por quem
 * chama. É isso que permite ao timer sobreviver corretamente a fechar/reabrir o app: ao
 * restaurar do disco, basta chamar [tick] com o horário atual para saber exatamente
 * quanto tempo resta (ou se já deveria ter terminado).
 *
 * Sem dependência de Android — testável em JVM puro.
 */
object TimerController {

    /** Cria e inicia um novo timer de [durationMillis], a partir de [nowMillis]. */
    fun start(durationMillis: Long, nowMillis: Long, id: Long = nowMillis): DeskTimer {
        return DeskTimer(
            id = id,
            durationMillis = durationMillis,
            endTimeMillis = nowMillis + durationMillis,
            remainingMillis = durationMillis,
            status = TimerStatus.RUNNING
        )
    }

    /** Congela o tempo restante. Sem efeito se o timer não estiver RUNNING. */
    fun pause(timer: DeskTimer, nowMillis: Long): DeskTimer {
        if (timer.status != TimerStatus.RUNNING) return timer
        val remaining = ((timer.endTimeMillis ?: nowMillis) - nowMillis).coerceAtLeast(0L)
        return timer.copy(
            status = TimerStatus.PAUSED,
            remainingMillis = remaining,
            endTimeMillis = null
        )
    }

    /** Retoma exatamente do tempo restante congelado. Sem efeito se não estiver PAUSED. */
    fun resume(timer: DeskTimer, nowMillis: Long): DeskTimer {
        if (timer.status != TimerStatus.PAUSED) return timer
        return timer.copy(
            status = TimerStatus.RUNNING,
            endTimeMillis = nowMillis + timer.remainingMillis
        )
    }

    /**
     * Reinicia do zero, com a MESMA duração original, voltando a rodar. Sem efeito se
     * não houver timer ativo (IDLE/FINISHED/CANCELED) — não existe duração para reiniciar.
     */
    fun restart(timer: DeskTimer, nowMillis: Long): DeskTimer {
        if (timer.status != TimerStatus.RUNNING && timer.status != TimerStatus.PAUSED) return timer
        return start(durationMillis = timer.durationMillis, nowMillis = nowMillis, id = timer.id)
    }

    /** Cancela e volta imediatamente para um estado limpo (IDLE) — sem timer ativo. */
    fun cancel(timer: DeskTimer): DeskTimer = DeskTimer(status = TimerStatus.IDLE)

    /** Dispensa um timer FINISHED, voltando para IDLE. Chamado só pela ação da usuária. */
    fun dismiss(timer: DeskTimer): DeskTimer = DeskTimer(status = TimerStatus.IDLE)

    /**
     * Recalcula o estado a partir do relógio real. Chamado a cada segundo (para detectar
     * quando chega a zero) e também assim que o app abre, para restaurar corretamente um
     * timer que continuou "rodando" enquanto o app estava fechado.
     *
     * Sem efeito quando o timer não está RUNNING (PAUSED fica congelado de propósito).
     */
    fun tick(timer: DeskTimer, nowMillis: Long): DeskTimer {
        if (timer.status != TimerStatus.RUNNING) return timer
        val end = timer.endTimeMillis ?: return timer
        val remaining = end - nowMillis

        return if (remaining <= 0L) {
            timer.copy(status = TimerStatus.FINISHED, remainingMillis = 0L, endTimeMillis = null)
        } else {
            timer.copy(remainingMillis = remaining)
        }
    }
}
