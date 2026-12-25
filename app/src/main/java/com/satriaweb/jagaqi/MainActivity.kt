package com.satriaweb.jagaqi

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import rikka.shizuku.Shizuku
import java.io.File

class MainActivity : ComponentActivity() {
    // Dibuat saat pertama dipakai, jadi layar laporan crash tidak ikut menyentuhnya
    private val model: Model by viewModels()

    private val mintaNotifikasi = registerForActivityResult(ActivityResultContracts.RequestPermission()) { boleh ->
        model.aturPantau(true)
        if (!boleh) model.pesan("Pemantau tetap mencatat, tapi notifikasinya tidak tampil karena izinnya ditolak.")
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val berkas = File(filesDir, App.BERKAS_CRASH)
        val laporan = if (berkas.exists()) runCatching { berkas.readText() }.getOrNull() else null
        setContent {
            Tema {
                Surface(
                    Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
                    color = MaterialTheme.colorScheme.background,
                ) {
                    var crash by rememberSaveable { mutableStateOf(laporan) }
                    val c = crash
                    if (c != null) {
                        LayarCrash(c) { berkas.delete(); crash = null }
                    } else {
                        AppUtama()
                    }
                }
            }
        }
        if (savedInstanceState == null) tangani(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tangani(intent)
    }

    /** Tombol "Tutup kamera" di notifikasi, saat Shizuku tidak aktif. */
    private fun tangani(niat: Intent?) {
        if (niat?.action == AKSI_TUTUP) HalamanSistem.saklarKamera(this)
    }

    @Composable
    private fun AppUtama() {
        val k by model.k.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { repeatOnLifecycle(Lifecycle.State.STARTED) { model.amati() } }

        val aksi = remember { aksi() }
        var diSetelan by rememberSaveable { mutableStateOf(false) }
        BackHandler(enabled = diSetelan) { diSetelan = false }
        if (diSetelan) {
            LayarSetelan(k, aksi) { diSetelan = false }
        } else {
            LayarUtama(k, aksi) { diSetelan = true }
        }
    }

    private fun aksi() = Aksi(
        aturSaklar = { tutup ->
            if (model.k.value.shizuku == StatusShizuku.SIAP) model.aturSaklar(tutup)
            else if (!HalamanSistem.saklarKamera(this)) model.pesan("Halaman pengaturan tidak bisa dibuka.")
        },
        cabut = model::cabut,
        beri = model::beri,
        hentikan = model::hentikan,
        cabutSemua = model::cabutSemua,
        pulihkanSemua = model::pulihkanSemua,
        infoAplikasi = { HalamanSistem.infoAplikasi(this, it) },
        privasi = { HalamanSistem.privasi(this) },
        aksesPenggunaan = { HalamanSistem.aksesPenggunaan(this) },
        nyalakanRiwayat = model::nyalakanRiwayat,
        hubungkanShizuku = {
            runCatching { Shizuku.requestPermission(ShellShizuku.KODE_IZIN) }
                .onFailure { model.pesan("Shizuku tidak menjawab. Buka Shizuku lalu jalankan lagi.") }
        },
        bukaShizuku = { HalamanSistem.aplikasiShizuku(this) },
        sambungUlang = { HalamanSistem.mulaiUlangJagaQi(this) },
        bukaSitus = { if (!HalamanSistem.situs(this, it)) model.pesan("Tidak ada aplikasi peramban.") },
        salin = { teks ->
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("JagaQi", teks))
            // Android 13+ sudah menampilkan tanda "disalin" sendiri
            if (Build.VERSION.SDK_INT < 33) model.pesan("Perintah disalin.")
        },
        aturPantau = { nyala ->
            val perluIzin = nyala && Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (perluIzin) mintaNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS) else model.aturPantau(nyala)
        },
        hapusCatatan = model::hapusCatatan,
        pesanSelesai = { model.pesan(null) },
    )

    companion object {
        const val AKSI_TUTUP = "com.satriaweb.jagaqi.BUKA_SAKLAR"
    }
}

/** Semua yang bisa dilakukan layar, supaya composable tidak perlu tahu Activity maupun Model. */
class Aksi(
    val aturSaklar: (tutup: Boolean) -> Unit,
    val cabut: (AppKamera) -> Unit,
    val beri: (AppKamera) -> Unit,
    val hentikan: (AppKamera) -> Unit,
    val cabutSemua: () -> Unit,
    val pulihkanSemua: () -> Unit,
    val infoAplikasi: (paket: String) -> Unit,
    val privasi: () -> Unit,
    val aksesPenggunaan: () -> Unit,
    val nyalakanRiwayat: () -> Unit,
    val hubungkanShizuku: () -> Unit,
    val bukaShizuku: () -> Unit,
    val sambungUlang: () -> Unit,
    val bukaSitus: (String) -> Unit,
    val salin: (String) -> Unit,
    val aturPantau: (Boolean) -> Unit,
    val hapusCatatan: () -> Unit,
    val pesanSelesai: () -> Unit,
)

@Composable
fun LayarCrash(laporan: String, onTutup: () -> Unit) {
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("JagaQi sempat berhenti", style = MaterialTheme.typography.headlineSmall)
        Text("Salin laporan di bawah lalu kirim ke pengembang, kemudian tekan Lanjutkan.")
        Button(onClick = {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Laporan JagaQi", laporan))
        }) { Text("Salin laporan") }
        OutlinedButton(onClick = onTutup) { Text("Lanjutkan") }
        Text(
            laporan,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        )
    }
}
