package com.satriaweb.jagaqi

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log

/** Membuka halaman pengaturan Android; tiap pabrikan beda-beda, jadi dicoba dari yang paling tepat. */
object HalamanSistem {
    /** Halaman yang memuat saklar "Akses kamera". */
    fun saklarKamera(ctx: Context): Boolean {
        // Di Android 13 aksi ini ada tapi bisa mendarat di beranda Setelan; halaman Privasi-nya yang memuat saklar
        val langsung = if (Build.VERSION.SDK_INT >= 34) arrayOf(Intent("android.settings.PRIVACY_CONTROLS")) else emptyArray()
        return buka(ctx, *langsung, Intent(Settings.ACTION_PRIVACY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun privasi(ctx: Context) = buka(ctx, Intent(Settings.ACTION_PRIVACY_SETTINGS), Intent(Settings.ACTION_SETTINGS))

    fun infoAplikasi(ctx: Context, paket: String) = buka(
        ctx,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", paket, null)),
        Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
    )

    fun aksesPenggunaan(ctx: Context) = buka(
        ctx,
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)),
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
    )

    fun aplikasiShizuku(ctx: Context): Boolean {
        val niat = ctx.packageManager.getLaunchIntentForPackage(ShellShizuku.PAKET) ?: return false
        return buka(ctx, niat)
    }

    /**
     * Memulai ulang proses JagaQi. Di Android 17, Shizuku 13.6.0 hanya menyapa aplikasi yang baru saja dibuka,
     * jadi JagaQi yang sudah terbuka lebih dulu tidak pernah tersambung.
     */
    fun mulaiUlangJagaQi(ctx: Context) {
        ctx.startActivity(Intent.makeRestartActivityTask(ComponentName(ctx, MainActivity::class.java)))
        Runtime.getRuntime().exit(0)
    }

    fun situs(ctx: Context, alamat: String) = buka(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(alamat)))

    private fun buka(ctx: Context, vararg niat: Intent): Boolean = niat.any { n ->
        runCatching { ctx.startActivity(n) }
            .onFailure { Log.i("JagaQi", "Halaman ${n.action} tidak bisa dibuka: ${it.javaClass.simpleName}") }
            .isSuccess
    }
}
