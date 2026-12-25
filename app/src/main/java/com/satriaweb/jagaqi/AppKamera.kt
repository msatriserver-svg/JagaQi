package com.satriaweb.jagaqi

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build

/** Satu aplikasi yang mencantumkan izin kamera di manifesnya. */
data class AppKamera(
    val paket: String,
    val nama: String,
    val diizinkan: Boolean,
    val sistem: Boolean,
    val nonaktif: Boolean,
)

object DaftarApp {
    fun muat(ctx: Context): List<AppKamera> {
        val pm = ctx.packageManager
        return terpasang(pm).mapNotNull { satu(pm, it) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.nama })
    }

    private fun terpasang(pm: PackageManager): List<PackageInfo> = if (Build.VERSION.SDK_INT >= 33) {
        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
    } else {
        pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
    }

    private fun satu(pm: PackageManager, info: PackageInfo): AppKamera? {
        if (info.requestedPermissions?.contains(Manifest.permission.CAMERA) != true) return null
        val app = info.applicationInfo ?: return null
        return AppKamera(
            paket = info.packageName,
            nama = runCatching { app.loadLabel(pm).toString() }.getOrDefault(info.packageName),
            diizinkan = diizinkan(info),
            sistem = sistem(app),
            nonaktif = !app.enabled,
        )
    }

    private fun diizinkan(info: PackageInfo): Boolean {
        val i = info.requestedPermissions?.indexOf(Manifest.permission.CAMERA) ?: -1
        val bendera = info.requestedPermissionsFlags?.getOrNull(i) ?: 0
        return bendera and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
    }

    private fun sistem(app: ApplicationInfo) = app.flags and ApplicationInfo.FLAG_SYSTEM != 0

    /** Nama paket yang punya izin kamera: sebagian bawaan HP, sebagian dipasang sendiri. */
    fun berizin(ctx: Context, maksTiapJenis: Int = 8): List<String> =
        terpasang(ctx.packageManager)
            .filter { it.applicationInfo?.enabled == true && diizinkan(it) }
            .groupBy { it.applicationInfo?.let(::sistem) }.values
            .flatMap { it.take(maksTiapJenis) }.map { it.packageName }

    fun punyaIzin(ctx: Context, paket: String): Boolean =
        ctx.packageManager.checkPermission(Manifest.permission.CAMERA, paket) == PackageManager.PERMISSION_GRANTED

    /** Nama yang bisa dibaca orang; bila tidak ketemu (mis. ada di Folder Aman) pakai nama paketnya. */
    fun nama(ctx: Context, paket: String): String = runCatching {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(paket, 0)).toString()
    }.getOrDefault(paket)
}
