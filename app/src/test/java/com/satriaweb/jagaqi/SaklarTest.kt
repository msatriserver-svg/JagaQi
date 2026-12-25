package com.satriaweb.jagaqi

import android.app.AppOpsManager.MODE_ALLOWED
import android.app.AppOpsManager.MODE_ERRORED
import android.app.AppOpsManager.MODE_FOREGROUND
import android.app.AppOpsManager.MODE_IGNORED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SaklarTest {
    @Test
    fun tertutupHanyaBilaSemuaDiabaikan() {
        assertEquals(true, simpulkanSaklar(listOf(MODE_IGNORED, MODE_IGNORED, MODE_IGNORED)))
        assertEquals(false, simpulkanSaklar(listOf(MODE_IGNORED, MODE_FOREGROUND, MODE_IGNORED)))
        assertEquals(false, simpulkanSaklar(listOf(MODE_IGNORED, MODE_ALLOWED)))
    }

    @Test
    fun tidakMenebakBilaTidakAdaPetunjuk() {
        assertNull(simpulkanSaklar(emptyList()))
        assertNull(simpulkanSaklar(listOf(MODE_ERRORED)))
    }
}
