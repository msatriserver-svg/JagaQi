package com.satriaweb.jagaqi

import android.app.AppOpsManager
import android.content.Context
import android.hardware.SensorPrivacyManager
import android.os.Build
import android.os.Process
import android.os.UserManager

/**
 * Saklar "Akses kamera" milik Android (12 ke atas): sekali dimatikan, semua aplikasi
 * termasuk kamera bawaan hanya mendapat gambar hitam atau ditolak.
 */
object Saklar {
    const val OP = AppOpsManager.OPSTR_CAMERA

    /** Aplikasi yang punya izin kamera, dipakai sebagai patokan di [tertutup]. */
    @Volatile
    private var patokan: List<String> = emptyList()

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
        var berlaku = patokan.filter { DaftarApp.punyaIzin(ctx, it) }
        // Banyak yang izinnya sudah dicabut (atau baru pertama kali): cari patokan baru
        if (berlaku.isEmpty() || berlaku.size * 2 < patokan.size) {
            berlaku = DaftarApp.berizin(ctx)
            patokan = berlaku
        }
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        simpulkanSaklar(berlaku.mapNotNull { paket ->
            // uid diambil baru: bisa berubah kalau aplikasinya sempat dipasang ulang
            runCatching { ops.unsafeCheckOpRawNoThrow(OP, ctx.packageManager.getPackageUid(paket, 0), paket) }.getOrNull()
        })
    }.getOrNull()

    /**
     * Nomor pengguna Android yang saklarnya perlu diatur. Mulai Android 13 sekali atur berlaku untuk semua, sedangkan
     * di Android 12 tiap profil (mis. profil kerja) punya saklar sendiri; ubin dan pengaturan HP pun mengatur semuanya.
     */
    fun pengguna(ctx: Context): List<Int> {
        val sendiri = Process.myUid() / 100_000
        if (Build.VERSION.SDK_INT >= 33) return listOf(sendiri)
        // hashCode milik UserHandle adalah nomor penggunanya
        val profil = runCatching { ctx.getSystemService(UserManager::class.java).userProfiles.map { it.hashCode() } }
        return (listOf(sendiri) + profil.getOrDefault(emptyList())).distinct()
    }

    fun didukung(ctx: Context): Boolean = runCatching {
        ctx.getSystemService(SensorPrivacyManager::class.java)
            .supportsSensorToggle(SensorPrivacyManager.Sensors.CAMERA)
    }.getOrDefault(true)
}

/**
 * Tertutup bila (hampir) semua patokan diabaikan. Beberapa yang masih boleh dimaklumi, karena pabrikan bisa saja
 * mengecualikan aplikasi bawaannya. Kalau meragukan, jawabannya terbuka: jangan sampai pengguna merasa aman padahal belum.
 */
fun simpulkanSaklar(mode: List<Int>): Boolean? {
    val boleh = mode.count { it == AppOpsManager.MODE_ALLOWED || it == AppOpsManager.MODE_FOREGROUND }
    val diabaikan = mode.count { it == AppOpsManager.MODE_IGNORED }
    return if (boleh + diabaikan == 0) null else diabaikan >= 4 * boleh && diabaikan > 0
}
