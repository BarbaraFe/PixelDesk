package com.pixeldesk.timer

/**
 * Estado do timer do PixelDesk.
 *
 * O campo importante para persistência correta é [endTimeMillis]: quando RUNNING, ele
 * guarda o horário final esperado (timestamp absoluto), não um contador. Isso é o que
 * permite recalcular o tempo restante corretamente mesmo depois do app ter sido fechado
 * e reaberto minutos depois — nunca perdemos tempo "parado".
 *
 * [remainingMillis] só é a fonte de verdade quando PAUSED (o timer está congelado nesse
 * valor); quando RUNNING, é recalculado a partir de [endTimeMillis] a cada tick.
 */
data class DeskTimer(
    val id: Long = 0L,
    val durationMillis: Long = 0L,
    val endTimeMillis: Long? = null,
    val remainingMillis: Long = 0L,
    val status: TimerStatus = TimerStatus.IDLE
)
