package com.satriaweb.jagaqi

import android.app.AppOpsManager
import android.content.Context
import android.hardware.SensorPrivacyManager

/**
 * Saklar "Akses kamera" milik Android (12 ke atas): sekali dimatikan, semua aplikasi
 * termasuk kamera bawaan hanya mendapat gambar hitam atau ditolak.
 */
object Saklar {
    const val OP = AppOpsManager.OPSTR_CAMERA
    private const val MIN_PATOKAN = 2
    private const val MAKS_PATOKAN = 8

    /** Aplikasi yang punya izin kamera, dipakai sebagai patokan di [tertutup]. */
    @Volatile
    private var tersimpan: List<String> = emptyList()

    /**
     * true = tertutup, false = terbuka, null = tidak bisa dibaca di HP ini. Jangan dipanggil di main thread.
     *
     * Android tidak memberi tahu keadaan saklar ke aplikasi biasa. Tapi selama tertutup, op "camera" dibatasi untuk
     * semua aplikasi, jadi bisa ditanyakan: apakah aplikasi yang punya izin kamera pun sekarang diabaikan?
     * Dipakai mode mentah supaya jawabannya tidak bergantung pada aplikasinya sedang tampil atau tidak.
     *
     * Jangan pakai op "phone_call_camera" untuk ini: Telecom selalu membatasinya, jadi selalu terlihat tertutup.
     */
    fun tertutup(ctx: Context): Boolean? = runCatching {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mode = patokan(ctx).mapNotNull { paket ->
            // uid diambil baru: bisa berubah kalau aplikasinya sempat dipasang ulang
            runCatching { ops.unsafeCheckOpRawNoThrow(OP, ctx.packageManager.getPackageUid(paket, 0), paket) }.getOrNull()
        }
        simpulkanSaklar(mode)
    }.getOrNull()

    private fun patokan(ctx: Context): List<String> {
        val masih = tersimpan.filter { DaftarApp.punyaIzin(ctx, it) }
        if (masih.size >= MIN_PATOKAN) return masih
        return DaftarApp.berizin(ctx, MAKS_PATOKAN).also { tersimpan = it }
    }

    fun didukung(ctx: Context): Boolean = runCatching {
        ctx.getSystemService(SensorPrivacyManager::class.java)
            .supportsSensorToggle(SensorPrivacyManager.Sensors.CAMERA)
    }.getOrDefault(true)
}

/** Satu patokan saja masih boleh berarti saklarnya terbuka; yang diabaikan sendirian bisa karena sebab lain. */
fun simpulkanSaklar(mode: List<Int>): Boolean? = when {
    mode.any { it == AppOpsManager.MODE_ALLOWED || it == AppOpsManager.MODE_FOREGROUND } -> false
    mode.any { it == AppOpsManager.MODE_IGNORED } -> true
    else -> null
}
