package com.pixeldesk.weather

import kotlin.math.roundToInt

/** Arredonda e formata como "23°C" — nunca mostra casas decimais na tela (requisito 10). */
fun formatTemperature(value: Double): String = "${value.roundToInt()}°C"

/**
 * Formata há quanto tempo os dados em cache foram obtidos, ex.: "HÁ 1H20", "HÁ 45MIN".
 * Usado só quando o clima exibido veio do cache local por falta de conexão (requisito 16).
 */
fun formatElapsedSince(updatedAt: Long, nowMillis: Long): String {
    val elapsedMinutes = ((nowMillis - updatedAt) / 60_000L).coerceAtLeast(0)
    return when {
        elapsedMinutes < 1 -> "AGORA"
        elapsedMinutes < 60 -> "HÁ ${elapsedMinutes}MIN"
        else -> {
            val hours = elapsedMinutes / 60
            val minutes = elapsedMinutes % 60
            if (minutes == 0L) "HÁ ${hours}H" else "HÁ ${hours}H$minutes"
        }
    }
}
