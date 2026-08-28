package com.pixeldesk.clock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Snapshot imutável do relógio, pronto para ser exibido pela UI. */
data class ClockSnapshot(
    val time: String,
    val dateLine: String
)

private val DIAS_SEMANA = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SAB")
private val MESES = listOf(
    "JAN", "FEV", "MAR", "ABR", "MAI", "JUN",
    "JUL", "AGO", "SET", "OUT", "NOV", "DEZ"
)

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

private fun formatNow(): ClockSnapshot {
    val now = LocalDateTime.now()
    val time = TIME_FORMATTER.format(now)

    // DayOfWeek.value: 1 = segunda ... 7 = domingo. DIAS_SEMANA começa em domingo (índice 0).
    val diaSemana = DIAS_SEMANA[now.dayOfWeek.value % 7]
    val mes = MESES[now.monthValue - 1]
    val dateLine = "$diaSemana • ${now.dayOfMonth} $mes • ${now.year}"

    return ClockSnapshot(time = time, dateLine = dateLine)
}

/** Formata um instante (epoch millis) como "HH:mm" no fuso horário local — usado pela agenda. */
fun formatClockTime(epochMillis: Long): String {
    val zoned = java.time.Instant.ofEpochMilli(epochMillis).atZone(java.time.ZoneId.systemDefault())
    return TIME_FORMATTER.format(zoned)
}

/**
 * Relógio reativo: atualiza a cada segundo enquanto estiver na composição.
 * Como o formato exibido é "HH:mm", o segundo exato não aparece na tela, mas atualizar
 * a cada segundo garante que o minuto mude sem atraso perceptível.
 */
@Composable
fun rememberClock(): State<ClockSnapshot> {
    return produceState(initialValue = formatNow()) {
        while (true) {
            value = formatNow()
            delay(1000L)
        }
    }
}

/**
 * Epoch millis atual, atualizado a cada segundo — usado pela 0.3 para calcular contagens
 * regressivas de compromissos. Mantido separado de [rememberClock] (em vez de expor
 * millis por lá) para não alterar o contrato de algo que já funciona; o custo de um
 * segundo `produceState` a mais, atualizando 1x/segundo, é desprezível no A11.
 */
@Composable
fun rememberNowMillis(): State<Long> {
    return produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000L)
        }
    }
}
