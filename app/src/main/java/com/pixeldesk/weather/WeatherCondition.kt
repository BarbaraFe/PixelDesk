package com.pixeldesk.weather

/**
 * Condições climáticas amigáveis para exibição.
 *
 * A UI nunca vê o código bruto da API (requisito 8) — só este enum, com um [label] já
 * em português. [fromWmoCode] centraliza o mapeamento em um único lugar.
 */
enum class WeatherCondition(val label: String) {
    CLEAR("CÉU LIMPO"),
    PARTLY_CLOUDY("PARC. NUBLADO"),
    CLOUDY("NUBLADO"),
    FOG("NEBLINA"),
    DRIZZLE("GAROA"),
    RAIN("CHUVA"),
    SNOW("NEVE"),
    THUNDERSTORM("TEMPESTADE"),
    UNKNOWN("—");

    companion object {
        /**
         * Traduz o "weather code" da Open-Meteo (padrão WMO 4677) para uma condição
         * amigável. Referência: https://open-meteo.com/en/docs (seção WMO Weather codes).
         */
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> UNKNOWN
        }
    }
}
