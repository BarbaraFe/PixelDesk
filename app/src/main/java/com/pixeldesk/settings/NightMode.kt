package com.pixeldesk.settings

import java.time.LocalTime

object NightMode {
    val START: LocalTime = LocalTime.of(22, 0)
    val END: LocalTime = LocalTime.of(7, 0)

    const val NIGHT_ACTIVE_FACTOR = 0.5f
    const val NIGHT_REST_FACTOR = 0.5f

    fun isNightTime(now: LocalTime = LocalTime.now()): Boolean {
        return if (START > END) {
            now >= START || now < END
        } else {
            now >= START && now < END
        }
    }
}
