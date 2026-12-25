package com.satriaweb.jagaqi

import android.app.AppOpsManager
import android.content.Context
import android.hardware.SensorPrivacyManager
import android.os.Process

/**
 * Saklar "Akses kamera" milik Android (12 ke atas): sekali dimatikan, semua aplikasi
 * termasuk kamera bawaan hanya mendapat gambar hitam atau ditolak.
 */
object Saklar {
    /**
     * Saat saklar dimatikan, sistem membatasi op "camera" dan "phone_call_camera" untuk semua aplikasi.
     * Yang kedua tidak terikat izin CAMERA, jadi JagaQi bisa membaca keadaannya tanpa izin itu.
     */
    const val OP = "android:phone_call_camera"

    /** true = tertutup, false = terbuka, null = tidak bisa dibaca di HP ini. */
    fun tertutup(ctx: Context): Boolean? = runCatching {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        ops.unsafeCheckOpNoThrow(OP, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_IGNORED
    }.getOrNull()

    fun didukung(ctx: Context): Boolean = runCatching {
        ctx.getSystemService(SensorPrivacyManager::class.java)
            .supportsSensorToggle(SensorPrivacyManager.Sensors.CAMERA)
    }.getOrDefault(true)
}
