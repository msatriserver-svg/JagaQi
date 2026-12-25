package com.satriaweb.jagaqi

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Mencatat setiap kali kamera menyala. Hanya berjalan bila dinyalakan pengguna. */
class PantauService : Service() {
    private val lingkup = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var dimulai = false

    @Volatile
    private var sesi: Catatan? = null

    @Volatile
    private var gagalTutup = false

    @Volatile
    private var tertutup = false

    private val saatSaklar = AppOpsManager.OnOpChangedListener { _, _ ->
        lingkup.launch { perbarui() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val jenis = if (android.os.Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
            ServiceCompat.startForeground(this, ID_NOTIF, notifikasi(), jenis)
        } catch (e: Exception) {
            // Mis. sistem menghidupkan ulang layanan saat aplikasi di latar; akan dicoba lagi saat JagaQi dibuka
            Log.w("JagaQi", "Pemantau tidak bisa dimulai", e)
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == AKSI_TUTUP) lingkup.launch { tutupKamera() }
        if (!dimulai) {
            dimulai = true
            hidup = true
            runCatching {
                getSystemService(AppOpsManager::class.java).startWatchingMode(Saklar.OP, null, saatSaklar)
            }
            lingkup.launch { pantau() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        hidup = false
        lingkup.cancel()
        runCatching { getSystemService(AppOpsManager::class.java).stopWatchingMode(saatSaklar) }
        sesi?.let { BukuCatatan.simpan(this, it.copy(selesai = System.currentTimeMillis())) }
        super.onDestroy()
    }

    private suspend fun pantau() {
        BukuCatatan.muat(this)
        kameraAktif(this).collectLatest { aktif ->
            if (aktif.isEmpty()) {
                // Pindah kamera depan/belakang sempat terlihat "kosong" sebentar
                if (sesi != null) delay(JEDA_SELESAI)
                sesi?.let { BukuCatatan.simpan(this, it.copy(selesai = System.currentTimeMillis())) }
                sesi = null
                perbarui()
            } else {
                if (sesi == null) {
                    sesi = Catatan(System.currentTimeMillis(), 0, "", false).also { BukuCatatan.simpan(this, it) }
                    perbarui()
                }
                var jeda = 250L
                while (true) {
                    delay(jeda)
                    kenali()
                    jeda = minOf(jeda * 2, 5_000L)
                }
            }
        }
    }

    /** Mengisi atau memperbaiki nama pemakai pada catatan yang sedang berjalan. */
    private fun kenali() {
        val lama = sesi ?: return
        val siapa = Pelacak.cari(this, lama.mulai).firstOrNull() ?: return
        val baru = lanjutkan(lama, siapa, System.currentTimeMillis())
        if (baru.isEmpty()) return
        baru.forEach { BukuCatatan.simpan(this, it) }
        sesi = baru.last()
        perbarui()
    }

    private suspend fun tutupKamera() {
        val hasil = ShellShizuku.jalankan(Perintah.saklar(Saklar.pengguna(this), true))
        delay(300)
        if (Saklar.tertutup(this) != true) {
            Log.w("JagaQi", "Gagal menutup kamera: $hasil")
            gagalTutup = true
            perbarui()
            delay(LAMA_PESAN_GAGAL)
            gagalTutup = false
        }
        perbarui()
    }

    /** Membaca keadaan terbaru lalu menampilkannya; dipanggil dari [lingkup], bukan main thread. */
    private fun perbarui() {
        tertutup = Saklar.tertutup(this) == true
        if (hidup) getSystemService(NotificationManager::class.java).notify(ID_NOTIF, notifikasi())
    }

    private fun notifikasi(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(KANAL, "Pemantauan kamera", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Tetap tampil selama pemantauan dinyalakan"
                setShowBadge(false)
            }
        )
        val s = sesi
        val judul: String
        val teks: String
        when {
            tertutup -> { judul = "Kamera tertutup"; teks = "Semua aplikasi tidak bisa memakai kamera" }
            gagalTutup -> { judul = "Kamera masih terbuka"; teks = "Belum berhasil ditutup. Ketuk untuk membuka JagaQi." }
            s != null -> { judul = "Kamera sedang dipakai"; teks = namaPemakai(this, s.paket, s.pasti) }
            else -> { judul = "Memantau kamera"; teks = "Kamera tidak sedang dipakai" }
        }
        val b = NotificationCompat.Builder(this, KANAL)
            .setSmallIcon(if (tertutup) R.drawable.ic_kamera_mati else R.drawable.ic_kamera)
            .setContentTitle(judul)
            .setContentText(teks)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(bukaAplikasi(null))
        if (!tertutup) {
            val aksi = if (ShellShizuku.status(this) == StatusShizuku.SIAP) {
                PendingIntent.getForegroundService(
                    this, 2, Intent(this, PantauService::class.java).setAction(AKSI_TUTUP), PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                bukaAplikasi(MainActivity.AKSI_TUTUP)
            }
            // Android menolak mengubah saklar selama HP terkunci, jadi kuncinya diminta dulu
            b.addAction(
                NotificationCompat.Action.Builder(R.drawable.ic_kamera_mati, "Tutup kamera", aksi)
                    .setAuthenticationRequired(true).build()
            )
        }
        return b.build()
    }

    private fun bukaAplikasi(aksi: String?): PendingIntent = PendingIntent.getActivity(
        this,
        if (aksi == null) 0 else 1,
        Intent(this, MainActivity::class.java).setAction(aksi)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val AKSI_TUTUP = "com.satriaweb.jagaqi.TUTUP_KAMERA"
        private const val KANAL = "pantau"
        private const val ID_NOTIF = 1
        private const val JEDA_SELESAI = 700L
        private const val LAMA_PESAN_GAGAL = 15_000L

        /** Layanan sedang hidup di proses ini. */
        @Volatile
        var hidup = false
            private set

        fun nyalakan(ctx: Context) = runCatching {
            ContextCompat.startForegroundService(ctx, Intent(ctx, PantauService::class.java))
        }.onFailure { Log.w("JagaQi", "Pemantau gagal dinyalakan", it) }.isSuccess

        fun matikan(ctx: Context) {
            ctx.stopService(Intent(ctx, PantauService::class.java))
        }
    }
}

/**
 * Catatan yang harus disimpan setelah pemakai kamera dikenali; kosong = tidak ada yang berubah.
 * Dugaan boleh diganti nama yang pasti, tapi nama yang pasti tidak pernah ditimpa dugaan.
 */
fun lanjutkan(lama: Catatan, siapa: Pemakai, kini: Long): List<Catatan> = when {
    lama.paket == siapa.paket && lama.pasti == siapa.pasti -> emptyList()
    lama.pasti && !siapa.pasti -> emptyList()
    lama.pasti && lama.paket != siapa.paket ->
        // Kamera berpindah tangan tanpa sempat mati
        listOf(lama.copy(selesai = kini), Catatan(kini, 0, siapa.paket, true))
    else -> listOf(lama.copy(paket = siapa.paket, pasti = siapa.pasti))
}

fun namaPemakai(ctx: Context, paket: String, pasti: Boolean): String = when {
    paket.isEmpty() -> "Aplikasinya belum diketahui"
    pasti -> DaftarApp.nama(ctx, paket)
    else -> "Kemungkinan ${DaftarApp.nama(ctx, paket)}"
}

/** Menghidupkan lagi pemantau setelah HP dimulai ulang atau JagaQi diperbarui. */
class PenerimaMulai : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (Setelan(context).pantau) PantauService.nyalakan(context)
    }
}
