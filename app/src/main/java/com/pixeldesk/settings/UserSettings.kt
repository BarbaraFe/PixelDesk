package com.pixeldesk.settings

import com.pixeldesk.config.AppConfig

/**
 * Configurações da usuária, persistidas via DataStore.
 *
 * Os valores padrão aqui espelham os defaults de [AppConfig]: enquanto nada tiver sido
 * salvo ainda (primeira execução após atualizar da 0.1), o comportamento do app
 * continua idêntico ao da versão anterior.
 */
data class UserSettings(
    val activeBrightness: Float = AppConfig.DEFAULT_ACTIVE_BRIGHTNESS,
    val restBrightness: Float = AppConfig.DEFAULT_REST_BRIGHTNESS,
    val restAfterMs: Long = AppConfig.DEFAULT_REST_AFTER_MS,
    val nightModeEnabled: Boolean = false,
    // Novidade da 0.3: guarda se a tela de permissão do calendário já foi mostrada
    // (permitida ou recusada), para não insistir a cada vez que o app abre.
    val calendarPermissionRequested: Boolean = false,
    // Novidades da 0.4: cidade configurada para o clima, coordenadas já resolvidas por
    // geocodificação (nulas até a primeira consulta bem-sucedida — assim não
    // geocodificamos de novo a cada atualização), e o intervalo entre atualizações.
    val weatherCity: String = AppConfig.DEFAULT_WEATHER_CITY,
    val weatherLatitude: Double? = null,
    val weatherLongitude: Double? = null,
    val weatherUpdateIntervalMs: Long = AppConfig.DEFAULT_WEATHER_UPDATE_INTERVAL_MS,
    // Novidade da 0.5: orientação de tela configurável.
    val orientationMode: OrientationMode = OrientationMode.AUTO
)
