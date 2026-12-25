package com.satriaweb.jagaqi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AksesTest {
    @Test
    fun gabungDuaOp() {
        val a = Akses("wa", berjalan = false, terakhir = 5, terakhirLatar = 0, ditolak = 9)
        val b = Akses("wa", berjalan = true, terakhir = 3, terakhirLatar = 3, ditolak = 0)
        assertEquals(Akses("wa", true, 5, 3, 9), a.gabung(b))
    }

    @Test
    fun diamDiamHanyaBilaTerakhirnyaDiLatar() {
        assertTrue(Akses("a", false, 5, 5, 0).diamDiam)
        assertFalse(Akses("a", false, 5, 3, 0).diamDiam)
        assertFalse(Akses("a", false, 0, 0, 0).diamDiam)
    }
}
