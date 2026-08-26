package com.pixeldesk.settings

import com.pixeldesk.config.AppConfig

data class UserSettings(
    val activeBrightness: Float = AppConfig.DEFAULT_ACTIVE_BRIGHTNESS,
    val restBrightness: Float = AppConfig.DEFAULT_REST_BRIGHTNESS,
    val restAfterMs: Long = AppConfig.DEFAULT_REST_AFTER_MS,
    val nightModeEnabled: Boolean = false
)
