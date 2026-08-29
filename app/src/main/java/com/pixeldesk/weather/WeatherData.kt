package com.pixeldesk.weather

/**
 * Clima já traduzido para um modelo próprio do PixelDesk (requisito 7). Campos opcionais
 * (nulos) significam "a API não forneceu esse dado" — a UI deve ocultar o campo, nunca
 * inventar um valor (requisitos 12 e 13).
 */
data class WeatherData(
    val temperature: Double,
    val feelsLike: Double?,
    val minTemperature: Double?,
    val maxTemperature: Double?,
    val condition: WeatherCondition,
    val locationLabel: String,
    val updatedAt: Long
)
