package com.pixeldesk.state

/**
 * Estados possíveis do PixelDesk.
 *
 * ATIVO    -> brilho máximo, interface completa, acabou de haver interação.
 * REPOUSO  -> brilho reduzido, interface minimalista, sem interação recente.
 */
enum class DeviceState {
    ATIVO,
    REPOUSO
}
