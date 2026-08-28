package com.pixeldesk.settings

import java.time.LocalTime

/**
 * Regras do modo noturno.
 *
 * Nesta versão os horários ficam fixos como constantes (conforme pedido: não é
 * necessário criar uma tela de configuração de horário na 0.2). Para alterar a janela
 * noturna no futuro, basta editar [START] e [END] aqui.
 */
object NightMode {

    val START: LocalTime = LocalTime.of(22, 0)
    val END: LocalTime = LocalTime.of(7, 0)

    /** Fator aplicado ao brilho ATIVO configurado, quando dentro da janela noturna. */
    const val NIGHT_ACTIVE_FACTOR = 0.5f

    /** Fator aplicado ao brilho de REPOUSO configurado, quando dentro da janela noturna. */
    const val NIGHT_REST_FACTOR = 0.5f

    /**
     * Retorna true se [now] está dentro da janela [START]–[END].
     * Lida corretamente com janelas que cruzam a meia-noite (ex.: 22:00 → 07:00).
     */
    fun isNightTime(now: LocalTime = LocalTime.now()): Boolean {
        return if (START > END) {
            now >= START || now < END
        } else {
            now >= START && now < END
        }
    }
}
