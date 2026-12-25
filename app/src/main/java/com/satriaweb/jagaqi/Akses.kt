package com.satriaweb.jagaqi

import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log

/** Catatan resmi Android tentang pemakaian kamera oleh satu aplikasi. Waktu 0 = belum pernah. */
data class Akses(
    val paket: String,
    val berjalan: Boolean,
    val terakhir: Long,
    val terakhirLatar: Long,
    val ditolak: Long,
) {
    fun gabung(lain: Akses) = Akses(
        paket = paket,
        berjalan = berjalan || lain.berjalan,
        terakhir = maxOf(terakhir, lain.terakhir),
        terakhirLatar = maxOf(terakhirLatar, lain.terakhirLatar),
        ditolak = maxOf(ditolak, lain.ditolak),
    )

    /** Pemakaian terakhirnya terjadi saat aplikasinya tidak tampil di layar. */
    val diamDiam: Boolean get() = terakhir > 0 && terakhirLatar == terakhir
}

/**
 * Membaca AppOps, sumber yang sama dengan Dasbor Privasi Android. Butuh izin GET_APP_OPS_STATS yang
 * hanya bisa diberikan lewat ADB atau Shizuku, cukup sekali. API-nya @SystemApi sehingga dipanggil
 * dengan refleksi; bila suatu saat hilang, aplikasi tetap jalan tanpa bagian ini.
 */
object RiwayatSistem {
    const val IZIN = "android.permission.GET_APP_OPS_STATS"
    private const val SEMUA_BENDERA = 0x1f // AppOpsManager.OP_FLAGS_ALL
    private val op = arrayOf(AppOpsManager.OPSTR_CAMERA, Saklar.OP)

    fun boleh(ctx: Context): Boolean = ctx.checkSelfPermission(IZIN) == PackageManager.PERMISSION_GRANTED

    /** null = tidak boleh atau gagal dibaca. */
    fun baca(ctx: Context): Map<String, Akses>? {
        if (!boleh(ctx)) return null
        return runCatching {
            val ops = ctx.getSystemService(AppOpsManager::class.java)
            val hasil = AppOpsManager::class.java
                .getMethod("getPackagesForOps", Array<String>::class.java)
                .invoke(ops, op) as? List<*>
            olah(hasil.orEmpty())
        }.onFailure { Log.w("JagaQi", "Catatan sistem gagal dibaca", it) }.getOrNull()
    }

    private fun olah(semua: List<*>): Map<String, Akses> {
        val hasil = HashMap<String, Akses>()
        for (p in semua.filterNotNull()) {
            val paket = p.javaClass.getMethod("getPackageName").invoke(p) as String
            val daftarOp = p.javaClass.getMethod("getOps").invoke(p) as List<*>
            for (o in daftarOp.filterNotNull()) {
                val akses = Akses(
                    paket = paket,
                    berjalan = o.javaClass.getMethod("isRunning").invoke(o) as Boolean,
                    terakhir = waktu(o, "getLastAccessTime"),
                    terakhirLatar = waktu(o, "getLastAccessBackgroundTime"),
                    ditolak = waktu(o, "getLastRejectTime"),
                )
                hasil[paket] = hasil[paket]?.gabung(akses) ?: akses
            }
        }
        return hasil
    }

    private fun waktu(o: Any, metode: String): Long =
        maxOf(0L, o.javaClass.getMethod(metode, Int::class.javaPrimitiveType).invoke(o, SEMUA_BENDERA) as Long)
}
