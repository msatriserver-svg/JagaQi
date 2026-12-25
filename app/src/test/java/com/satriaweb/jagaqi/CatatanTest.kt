package com.satriaweb.jagaqi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatatanTest {
    private val dugaan = Pemakai("wa", false)
    private val pasti = Pemakai("wa", true)

    @Test
    fun bolakBalikKeBerkas() {
        for (c in listOf(Catatan(1, 2, "com.a", true), Catatan(5, 0, "", false))) assertEquals(c, Catatan.dari(c.baris()))
        for (rusak in listOf("", "x\t1\ta\t1", "1\t2\ta", "1\t2\ta\t1\t9")) assertNull(Catatan.dari(rusak))
    }

    @Test
    fun gantiBukanDobelDanDibatasi() {
        val awal = listOf(Catatan(2, 0, "", false), Catatan(1, 1, "a", true))
        assertEquals(listOf(Catatan(2, 3, "b", true), Catatan(1, 1, "a", true)), awal.dengan(Catatan(2, 3, "b", true)))
        val penuh = (1L..200L).fold(emptyList<Catatan>()) { l, i -> l.dengan(Catatan(i, i, "a", true)) }
        val lebih = penuh.dengan(Catatan(201, 0, "b", true))
        assertEquals(200, lebih.size)
        assertEquals(201, lebih.first().mulai)
        assertEquals(2, lebih.last().mulai)
    }

    @Test
    fun namaMenyusul() {
        val kosong = Catatan(1, 0, "", false)
        assertEquals(listOf(Catatan(1, 0, "wa", false)), lanjutkan(kosong, dugaan, 9))
        assertEquals(listOf(Catatan(1, 0, "wa", true)), lanjutkan(kosong, pasti, 9))
        assertTrue(lanjutkan(Catatan(1, 0, "wa", false), dugaan, 9).isEmpty())
    }

    @Test
    fun dugaanSalahDiperbaiki() {
        assertEquals(listOf(Catatan(1, 0, "wa", true)), lanjutkan(Catatan(1, 0, "ig", false), pasti, 9))
    }

    @Test
    fun namaPastiTidakDitimpaDugaan() {
        assertTrue(lanjutkan(Catatan(1, 0, "ig", true), dugaan, 9).isEmpty())
    }

    @Test
    fun berpindahTangan() {
        assertEquals(
            listOf(Catatan(1, 9, "ig", true), Catatan(9, 0, "wa", true)),
            lanjutkan(Catatan(1, 0, "ig", true), pasti, 9),
        )
    }
}
