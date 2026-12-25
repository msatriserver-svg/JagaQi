package com.satriaweb.jagaqi

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process

/** [pasti] = dari catatan sistem; kalau tidak, hanya dugaan dari aplikasi yang sedang tampil. */
data class Pemakai(val paket: String, val pasti: Boolean)

/** Mencari siapa yang sedang memakai kamera, dari sumber terbaik yang diizinkan pengguna. */
object Pelacak {
    /** [sejak] = waktu kamera mulai menyala. Daftar kosong = tidak diketahui. */
    fun cari(ctx: Context, sejak: Long, akses: Map<String, Akses>? = RiwayatSistem.baca(ctx)): List<Pemakai> {
        val pasti = akses.orEmpty().values.filter { it.berjalan }.map { Pemakai(it.paket, true) }
        if (pasti.isNotEmpty()) return pasti.sortedBy { it.paket }
        return Perkiraan.appDepan(ctx, sejak)?.let { listOf(Pemakai(it, false)) }.orEmpty()
    }
}

/** Menebak dari riwayat aplikasi yang tampil di layar; butuh "Akses penggunaan" di pengaturan HP. */
object Perkiraan {
    private const val MENIT = 60_000L
    private const val TOLERANSI = 1_500L

    fun boleh(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        return when (ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT ->
                ctx.checkSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
            else -> false
        }
    }

    fun appDepan(ctx: Context, saat: Long): String? {
        if (!boleh(ctx)) return null
        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        // Biasanya cukup menengok sebentar; baru lebih jauh kalau aplikasinya sudah lama terbuka
        for (mundur in longArrayOf(10 * MENIT, 180 * MENIT)) {
            val peristiwa = runCatching { baca(usm, saat - mundur, saat + TOLERANSI) }.getOrDefault(emptyList())
            tebakDepan(peristiwa, saat + TOLERANSI) { it != ctx.packageName && DaftarApp.punyaIzin(ctx, it) }
                ?.let { return it }
        }
        return null
    }

    private fun baca(usm: UsageStatsManager, dari: Long, sampai: Long): List<Peristiwa> {
        val hasil = ArrayList<Peristiwa>()
        val aliran = usm.queryEvents(dari, sampai) ?: return hasil
        val e = UsageEvents.Event()
        while (aliran.hasNextEvent()) {
            aliran.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> hasil += Peristiwa(e.packageName, true, e.timeStamp)
                UsageEvents.Event.ACTIVITY_PAUSED -> hasil += Peristiwa(e.packageName, false, e.timeStamp)
            }
        }
        return hasil
    }
}

data class Peristiwa(val paket: String, val tampil: Boolean, val saat: Long)

/** Aplikasi yang terakhir tampil (dan belum ditinggalkan) pada waktu [saat] serta lolos [cocok]. */
fun tebakDepan(peristiwa: List<Peristiwa>, saat: Long, cocok: (String) -> Boolean): String? {
    val tampil = LinkedHashSet<String>()
    for (p in peristiwa.sortedBy { it.saat }) {
        if (p.saat > saat) break
        tampil.remove(p.paket)
        if (p.tampil) tampil.add(p.paket)
    }
    return tampil.lastOrNull(cocok)
}
