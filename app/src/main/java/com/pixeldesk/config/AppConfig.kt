package com.pixeldesk.config

/**
 * Configurações centrais do PixelDesk.
 *
 * A partir da 0.2, brilho ativo, brilho de repouso e tempo de repouso deixaram de ser
 * fixos: eles viraram valores padrão, usados apenas até a usuária configurar algo
 * diferente (persistido via [com.pixeldesk.settings.UserPreferences]). Isso preserva o
 * comportamento exato da 0.1 em uma instalação nova.
 */
object AppConfig {

    /** Nome exibido na tela principal. O nome do pacote/app Android continua em strings.xml. */
    const val APP_NAME = "PIXELDESK"

    const val VERSION = "0.5.1"

    // ---- Valores padrão (idênticos aos fixos da 0.1) ----
    const val DEFAULT_ACTIVE_BRIGHTNESS = 1.0f
    const val DEFAULT_REST_BRIGHTNESS = 0.08f
    const val DEFAULT_REST_AFTER_MS = 30_000L

    // ---- Limites permitidos na tela de configurações ----
    const val MIN_ACTIVE_BRIGHTNESS = 0.10f
    const val MAX_ACTIVE_BRIGHTNESS = 1.0f

    const val MIN_REST_BRIGHTNESS = 0.01f
    const val MAX_REST_BRIGHTNESS = 0.30f

    /** Opções de tempo de repouso oferecidas na tela de configurações. */
    val REST_DURATION_OPTIONS_MS = listOf(
        15_000L,
        30_000L,
        60_000L,
        120_000L,
        300_000L,
        600_000L
    )

    // ---- Novidades da 0.4: clima ----
    /**
     * Cidade padrão sugerida na primeira execução — totalmente editável em
     * Configurações. O A11-alvo deste projeto mora em Contagem/MG.
     */
    const val DEFAULT_WEATHER_CITY = "Contagem, MG"

    /** Intervalo padrão entre atualizações automáticas do clima (requisito 5: nada de polling agressivo). */
    const val DEFAULT_WEATHER_UPDATE_INTERVAL_MS = 30 * 60_000L

    /** Opções de intervalo oferecidas na tela de configurações. */
    val WEATHER_UPDATE_INTERVAL_OPTIONS_MS = listOf(
        15 * 60_000L,
        30 * 60_000L,
        60 * 60_000L,
        120 * 60_000L
    )

    // ---- Novidade da 0.5: timer ----
    const val DEFAULT_TIMER_HOURS = 0
    const val DEFAULT_TIMER_MINUTES = 25
    const val DEFAULT_TIMER_SECONDS = 0

    const val MIN_TIMER_HOURS = 0
    const val MIN_TIMER_MINUTES = 0
    const val MIN_TIMER_SECONDS = 0
    const val MAX_TIMER_HOURS = 12
    const val MAX_TIMER_MINUTES = 59
    const val MAX_TIMER_SECONDS = 59

    val TIMER_QUICK_PRESETS_MS = listOf(
        5 * 60_000L,
        10 * 60_000L,
        15 * 60_000L,
        25 * 60_000L,
        30 * 60_000L,
        45 * 60_000L,
        60 * 60_000L
    )

    const val MIN_TIMER_MS = 1_000L
    const val MAX_TIMER_MS = 12L * 60L * 60L * 1000L
}
