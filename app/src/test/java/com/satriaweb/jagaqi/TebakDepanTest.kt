package com.satriaweb.jagaqi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TebakDepanTest {
    private fun tampil(p: String, t: Long) = Peristiwa(p, true, t)
    private fun pergi(p: String, t: Long) = Peristiwa(p, false, t)
    private val semua: (String) -> Boolean = { true }

    @Test
    fun aplikasiTerakhirYangTampil() {
        val r = listOf(tampil("peluncur", 1), pergi("peluncur", 2), tampil("wa", 3))
        assertEquals("wa", tebakDepan(r, 10, semua))
    }

    @Test
    fun yangSudahDitinggalkanTidakDituduh() {
        val r = listOf(tampil("wa", 1), pergi("wa", 2))
        assertNull(tebakDepan(r, 10, semua))
    }

    @Test
    fun pindahHalamanDalamAplikasiYangSama() {
        val r = listOf(tampil("wa", 1), pergi("wa", 2), tampil("wa", 2))
        assertEquals("wa", tebakDepan(r, 10, semua))
    }

    @Test
    fun peristiwaSetelahWaktuItuDiabaikan() {
        val r = listOf(tampil("wa", 1), pergi("wa", 20), tampil("ig", 21))
        assertEquals("wa", tebakDepan(r, 10, semua))
    }

    @Test
    fun hanyaYangPunyaIzinKamera() {
        val r = listOf(tampil("wa", 1), tampil("catatan", 2))
        assertEquals("wa", tebakDepan(r, 10) { it == "wa" })
        assertNull(tebakDepan(r, 10) { false })
    }
}
