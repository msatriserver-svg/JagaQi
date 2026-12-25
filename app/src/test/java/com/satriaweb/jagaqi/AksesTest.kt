package com.satriaweb.jagaqi

import org.junit.Assert.assertEquals
import org.junit.Test

class AksesTest {
    @Test
    fun gabungDuaOp() {
        val a = Akses("wa", berjalan = false, terakhir = 5, ditolak = 9)
        val b = Akses("wa", berjalan = true, terakhir = 3, ditolak = 0)
        assertEquals(Akses("wa", berjalan = true, terakhir = 5, ditolak = 9), a.gabung(b))
    }
}
