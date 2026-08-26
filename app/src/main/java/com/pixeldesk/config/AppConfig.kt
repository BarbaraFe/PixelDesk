package com.pixeldesk.config

/**
 * Configurações centrais do PixelDesk.
 *
 * Tudo aqui foi pensado para ser fácil de alterar sem tocar no resto do código:
 * - Trocar o nome do produto (ex.: se "PixelDesk" for substituído por outro nome).
 * - Ajustar os tempos e níveis de brilho do modo ativo/repouso.
 */
object AppConfig {

    /** Nome exibido na tela principal. O nome do pacote/app Android continua em strings.xml. */
    const val APP_NAME = "PIXELDESK"

    const val VERSION = "0.2"

    // ---- Brilho ----
    /** Brilho da janela quando o dispositivo está em modo ATIVO (0.0f a 1.0f). */
    const val DEFAULT_ACTIVE_BRIGHTNESS = 1.0f

    /** Brilho da janela quando o dispositivo está em modo REPOUSO (0.0f a 1.0f). */
    const val DEFAULT_REST_BRIGHTNESS = 0.08f

    /** Tempo de inatividade (em milissegundos) até entrar em modo REPOUSO. */
    const val DEFAULT_REST_AFTER_MS = 30_000L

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
