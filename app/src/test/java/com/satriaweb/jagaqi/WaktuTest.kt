package com.satriaweb.jagaqi

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WaktuTest {
    private val wita = ZoneId.of("Asia/Makassar")
    private fun t(bln: Int, tgl: Int, jam: Int, mnt: Int, thn: Int = 2026) =
        ZonedDateTime.of(thn, bln, tgl, jam, mnt, 0, 0, wita).toInstant().toEpochMilli()

    private fun r(saat: Long) = waktuRelatif(saat, t(12, 25, 9, 30), wita)

    @Test
    fun relatif() {
        assertEquals("baru saja", r(t(12, 25, 9, 30)))
        assertEquals("baru saja", r(t(12, 25, 9, 31))) // jam HP sedikit meleset
        assertEquals("5 menit lalu", r(t(12, 25, 9, 25)))
        assertEquals("3 jam lalu", r(t(12, 25, 6, 10)))
        assertEquals("kemarin 23.50", r(t(12, 24, 23, 50)))
        assertEquals("45 menit lalu", waktuRelatif(t(12, 24, 23, 50), t(12, 25, 0, 35), wita))
        assertEquals("3 Nov 14.05", r(t(11, 3, 14, 5)))
        assertEquals("3 Nov 2025", r(t(11, 3, 14, 5, 2025)))
    }

    @Test
    fun lama() {
        assertEquals("sekejap", lamanya(400))
        assertEquals("12 detik", lamanya(12_900))
        assertEquals("3 menit", lamanya(200_000))
        assertEquals("1 jam", lamanya(3_600_000))
        assertEquals("1 jam 5 menit", lamanya(3_900_000))
    }
}
