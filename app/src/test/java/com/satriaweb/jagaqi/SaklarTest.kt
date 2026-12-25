package com.satriaweb.jagaqi

import android.app.AppOpsManager.MODE_ALLOWED
import android.app.AppOpsManager.MODE_ERRORED
import android.app.AppOpsManager.MODE_FOREGROUND
import android.app.AppOpsManager.MODE_IGNORED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SaklarTest {
    private fun mode(diabaikan: Int, boleh: Int) = List(diabaikan) { MODE_IGNORED } + List(boleh) { MODE_FOREGROUND }

    @Test
    fun keadaanBiasa() {
        assertEquals(true, simpulkanSaklar(mode(diabaikan = 10, boleh = 0)))
        assertEquals(false, simpulkanSaklar(mode(diabaikan = 0, boleh = 10)))
        assertEquals(false, simpulkanSaklar(listOf(MODE_ALLOWED)))
    }

    @Test
    fun pengecualianPabrikDimaklumi() {
        assertEquals(true, simpulkanSaklar(mode(diabaikan = 13, boleh = 3)))
        assertEquals(false, simpulkanSaklar(mode(diabaikan = 3, boleh = 13)))
    }

    @Test
    fun raguBerartiTerbuka() {
        assertEquals(false, simpulkanSaklar(mode(diabaikan = 3, boleh = 1)))
        assertEquals(false, simpulkanSaklar(mode(diabaikan = 8, boleh = 8)))
    }

    @Test
    fun tidakMenebakBilaTidakAdaPetunjuk() {
        assertNull(simpulkanSaklar(emptyList()))
        assertNull(simpulkanSaklar(listOf(MODE_ERRORED)))
    }
}
