package com.satriaweb.jagaqi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PerintahTest {
    @Test
    fun saklarKamera() {
        assertEquals("cmd sensor_privacy enable 0 camera", Perintah.saklar(listOf(0), tutup = true))
        assertEquals(
            "cmd sensor_privacy disable 0 camera ; cmd sensor_privacy disable 10 camera",
            Perintah.saklar(listOf(0, 10), tutup = false),
        )
    }

    @Test
    fun izinPerAplikasi() {
        assertEquals("cmd package revoke --user 0 com.whatsapp android.permission.CAMERA", Perintah.cabut(0, "com.whatsapp"))
        assertEquals("cmd package grant --user 0 com.whatsapp android.permission.CAMERA", Perintah.beri(0, "com.whatsapp"))
        assertEquals("cmd activity force-stop --user 0 com.whatsapp", Perintah.hentikan(0, "com.whatsapp"))
    }

    @Test
    fun namaPaketAnehDitolak() {
        for (jahat in listOf("", "com.a; reboot", "com.a\$(id)", "com.a b", "-rf", "com..a", "com.a\n", "com.a`id`", "a|b")) {
            assertThrows("harus ditolak: $jahat", IllegalArgumentException::class.java) { Perintah.cabut(0, jahat) }
        }
        for (wajar in listOf("android", "com.a_b.C1", "com.google.android.GoogleCamera")) assertEquals(wajar, Perintah.aman(wajar))
    }
}
