package com.pixeldesk.settings

import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightModeTest {

    @Test
    fun `23h e considerado noite`() {
        assertTrue(NightMode.isNightTime(LocalTime.of(23, 0)))
    }

    @Test
    fun `3h da manha e considerado noite`() {
        assertTrue(NightMode.isNightTime(LocalTime.of(3, 0)))
    }

    @Test
    fun `15h nao e considerado noite`() {
        assertFalse(NightMode.isNightTime(LocalTime.of(15, 0)))
    }

    @Test
    fun `22h00 em ponto ja e considerado noite`() {
        assertTrue(NightMode.isNightTime(LocalTime.of(22, 0)))
    }

    @Test
    fun `7h00 em ponto ja nao e mais considerado noite`() {
        assertFalse(NightMode.isNightTime(LocalTime.of(7, 0)))
    }
}
