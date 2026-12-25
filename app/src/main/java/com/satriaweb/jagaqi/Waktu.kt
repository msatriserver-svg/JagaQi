package com.satriaweb.jagaqi

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val id = Locale("id", "ID")
private val formatJam = DateTimeFormatter.ofPattern("HH.mm", id)
private val formatTanggal = DateTimeFormatter.ofPattern("d MMM HH.mm", id)
private val formatTahun = DateTimeFormatter.ofPattern("d MMM yyyy", id)

/** "baru saja", "5 menit lalu", "kemarin 14.05", "3 Des 09.12". */
fun waktuRelatif(saat: Long, kini: Long, zona: ZoneId = ZoneId.systemDefault()): String {
    val menit = (kini - saat) / 60_000
    val a = Instant.ofEpochMilli(saat).atZone(zona)
    val b = Instant.ofEpochMilli(kini).atZone(zona)
    val hari = ChronoUnit.DAYS.between(a.toLocalDate(), b.toLocalDate())
    return when {
        menit < 1 -> "baru saja"
        menit < 60 -> "$menit menit lalu"
        hari == 0L -> "${menit / 60} jam lalu"
        hari == 1L -> "kemarin ${formatJam.format(a)}"
        a.year == b.year -> formatTanggal.format(a)
        else -> formatTahun.format(a)
    }
}

/** "12 detik", "3 menit", "1 jam 5 menit". */
fun lamanya(ms: Long): String {
    val detik = ms / 1000
    return when {
        detik < 1 -> "sekejap"
        detik < 60 -> "$detik detik"
        detik < 3600 -> "${detik / 60} menit"
        else -> "${detik / 3600} jam" + (detik % 3600 / 60).let { if (it > 0) " $it menit" else "" }
    }
}
