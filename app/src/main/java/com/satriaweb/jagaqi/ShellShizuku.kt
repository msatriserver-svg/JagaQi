package com.satriaweb.jagaqi

import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

enum class StatusShizuku { TAK_TERPASANG, MATI, BELUM_IZIN, DITOLAK, SIAP }

data class Hasil(val kode: Int, val keluaran: String) {
    val sukses: Boolean get() = kode == 0
}

/**
 * Menjalankan perintah setingkat ADB lewat Shizuku. Sengaja memakai newProcess langsung, bukan UserService:
 * UserService milik Shizuku 13.6.0 gagal dimulai di Android 17 (RikkaApps/Shizuku#2800).
 */
object ShellShizuku {
    const val PAKET = "moe.shizuku.privileged.api"
    const val KODE_IZIN = 71

    fun status(ctx: Context): StatusShizuku {
        val hidup = runCatching { Shizuku.pingBinder() && !Shizuku.isPreV11() }.getOrDefault(false)
        if (!hidup) return if (terpasang(ctx)) StatusShizuku.MATI else StatusShizuku.TAK_TERPASANG
        return runCatching {
            when {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> StatusShizuku.SIAP
                Shizuku.shouldShowRequestPermissionRationale() -> StatusShizuku.DITOLAK
                else -> StatusShizuku.BELUM_IZIN
            }
        }.getOrDefault(StatusShizuku.MATI)
    }

    private fun terpasang(ctx: Context) =
        runCatching { ctx.packageManager.getPackageInfo(PAKET, 0) }.isSuccess

    suspend fun jalankan(perintah: String, batasMs: Long = 20_000): Hasil = withContext(Dispatchers.IO) {
        val proses: IRemoteProcess = try {
            val biner = Shizuku.getBinder() ?: return@withContext Hasil(-1, "Shizuku tidak aktif")
            IShizukuService.Stub.asInterface(biner).newProcess(arrayOf("sh", "-c", "{ $perintah ; } 2>&1"), null, null)
        } catch (e: Exception) {
            return@withContext Hasil(-1, e.message ?: e.javaClass.simpleName)
        }
        // Membaca keluaran tidak bisa dibatalkan, jadi prosesnya yang dimatikan bila terlalu lama
        val penjaga = launch {
            delay(batasMs)
            runCatching { proses.destroy() }
        }
        try {
            val teks = ParcelFileDescriptor.AutoCloseInputStream(proses.inputStream).bufferedReader().use { it.readText() }
            Hasil(proses.waitFor(), teks.trim())
        } catch (e: Exception) {
            Hasil(-1, e.message ?: e.javaClass.simpleName)
        } finally {
            penjaga.cancel()
        }
    }
}
