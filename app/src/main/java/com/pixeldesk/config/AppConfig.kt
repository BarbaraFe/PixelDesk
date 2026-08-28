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

    const val VERSION = "0.3.1"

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
}
