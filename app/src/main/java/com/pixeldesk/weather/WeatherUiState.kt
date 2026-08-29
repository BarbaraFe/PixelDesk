package com.pixeldesk.weather

/** Estado do bloco de clima na UI — espelha os requisitos 15, 17 e 18 (carregando, erro, offline). */
sealed class WeatherUiState {
    object Loading : WeatherUiState()

    /** Nenhuma cidade configurada ainda. */
    object NotConfigured : WeatherUiState()

    /** Erro de API ou sem internet, e sem nenhum cache disponível para usar como fallback. */
    object Unavailable : WeatherUiState()

    /** [isStale] = true quando [data] veio do cache (sem internet ou API fora do ar agora). */
    data class Ready(val data: WeatherData, val isStale: Boolean) : WeatherUiState()
}
