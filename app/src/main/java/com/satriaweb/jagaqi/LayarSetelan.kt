package com.satriaweb.jagaqi

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private const val SITUS = "https://github.com/msatriserver-svg/JagaQi"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LayarSetelan(k: Keadaan, aksi: Aksi, kembali: () -> Unit) {
    val ctx = LocalContext.current
    val pesan = remember { SnackbarHostState() }
    LaunchedEffect(k.pesan) {
        k.pesan?.let { pesan.showSnackbar(it); aksi.pesanSelesai() }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(pesan) },
        topBar = {
            TopAppBar(
                title = { Text("Setelan") },
                navigationIcon = {
                    IconButton(onClick = kembali, modifier = Modifier.testTag("kembali")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { tepi ->
        Column(
            Modifier.fillMaxSize().padding(tepi).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            JudulBagian("Memunculkan nama aplikasi", Modifier.padding(top = 4.dp))

            Kartu("Akses penggunaan", k.bolehPerkiraan) {
                Isi("Paling mudah. JagaQi menebak pemakai kamera dari aplikasi yang sedang tampil di layar.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = aksi.aksesPenggunaan, modifier = Modifier.testTag("akses-penggunaan")) {
                        Text(if (k.bolehPerkiraan) "Ubah" else "Nyalakan")
                    }
                    if (!k.bolehPerkiraan && Build.VERSION.SDK_INT >= 35) {
                        TextButton(onClick = { aksi.infoAplikasi(ctx.packageName) }) { Text("Info aplikasi JagaQi") }
                    }
                }
                if (!k.bolehPerkiraan && Build.VERSION.SDK_INT >= 35) {
                    Isi(
                        "Kalau HP menampilkan “Setelan dibatasi”: buka Info aplikasi JagaQi, ketuk ⋮ di pojok kanan atas, " +
                            "pilih “Izinkan setelan terbatas”, lalu coba lagi."
                    )
                }
            }

            Kartu("Catatan sistem", k.bolehRiwayat) {
                Isi(
                    "Paling akurat: nama pasti, waktu terakhir, dan percobaan yang ditolak. " +
                        "Cukup dinyalakan sekali dan tetap berlaku setelah HP dimulai ulang."
                )
                if (!k.bolehRiwayat) {
                    if (k.shizuku == StatusShizuku.SIAP) {
                        FilledTonalButton(
                            onClick = aksi.nyalakanRiwayat, enabled = !k.sibuk, modifier = Modifier.testTag("nyalakan-riwayat"),
                        ) { Text("Nyalakan lewat Shizuku") }
                    } else {
                        val perintah = remember { Perintah.adbRiwayat(ctx.packageName) }
                        Isi("Sambungkan HP ke komputer dengan USB debugging, lalu jalankan:")
                        SelectionContainer {
                            Text(
                                perintah,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp),
                            )
                        }
                        FilledTonalButton(onClick = { aksi.salin(perintah) }) { Text("Salin perintah") }
                    }
                }
            }

            JudulBagian("Tutup kamera sekali ketuk", Modifier.padding(top = 12.dp))
            Kartu("Shizuku", k.shizuku == StatusShizuku.SIAP) {
                Isi(
                    when (k.shizuku) {
                        StatusShizuku.TAK_TERPASANG ->
                            "Aplikasi terpisah yang memberi JagaQi kemampuan setingkat ADB. Tanpa Shizuku, tombol tutup " +
                                "membuka pengaturan HP. Setelah HP dimulai ulang, Shizuku perlu dijalankan lagi."
                        StatusShizuku.MATI ->
                            "Sudah terpasang, tapi belum tersambung. Buka Shizuku dan pastikan sudah berjalan, lalu sambungkan ulang."
                        StatusShizuku.BELUM_IZIN -> "Shizuku berjalan. Hubungkan supaya JagaQi boleh memakainya."
                        StatusShizuku.DITOLAK ->
                            "Izinnya pernah ditolak. Buka Shizuku, pilih aplikasi yang diizinkan, lalu nyalakan JagaQi."
                        StatusShizuku.SIAP -> "Tersambung. Kamera bisa ditutup langsung, begitu juga izin tiap aplikasi."
                    }
                )
                when (k.shizuku) {
                    StatusShizuku.TAK_TERPASANG ->
                        FilledTonalButton(onClick = { aksi.bukaSitus("$SITUS#shizuku") }) { Text("Cara memasang Shizuku") }
                    StatusShizuku.BELUM_IZIN ->
                        FilledTonalButton(onClick = aksi.hubungkanShizuku, modifier = Modifier.testTag("hubungkan")) { Text("Hubungkan") }
                    StatusShizuku.MATI -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = aksi.bukaShizuku) { Text("Buka Shizuku") }
                        TextButton(onClick = aksi.sambungUlang, modifier = Modifier.testTag("sambung-ulang")) { Text("Sambungkan ulang") }
                    }
                    StatusShizuku.DITOLAK ->
                        FilledTonalButton(onClick = aksi.bukaShizuku) { Text("Buka Shizuku") }
                    StatusShizuku.SIAP -> Unit
                }
            }

            JudulBagian("Pemantauan", Modifier.padding(top = 12.dp))
            Kartu(null, false) {
                Row(
                    Modifier.fillMaxWidth().testTag("pantau")
                        .toggleable(value = k.pantau, role = Role.Switch, onValueChange = aksi.aturPantau),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Pantau di latar belakang", style = MaterialTheme.typography.titleMedium)
                        Isi("Mencatat setiap kali kamera menyala. Notifikasinya tetap tampil selama pemantauan berjalan.")
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = k.pantau, onCheckedChange = null)
                }
                if (k.catatan.isNotEmpty()) {
                    TextButton(onClick = aksi.hapusCatatan) { Text("Hapus ${k.catatan.size} catatan") }
                }
            }

            JudulBagian("Tentang", Modifier.padding(top = 12.dp))
            Kartu(null, false) {
                Isi(
                    "JagaQi ${BuildConfig.VERSION_NAME}. Tidak punya izin internet dan tidak meminta izin kamera, " +
                        "jadi tidak bisa memotret maupun mengirim apa pun keluar dari HP ini."
                )
                TextButton(onClick = { aksi.bukaSitus(SITUS) }) { Text("Kode sumber di GitHub") }
            }
        }
    }
}

@Composable
private fun Kartu(judul: String?, aktif: Boolean, isi: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (judul != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(judul, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (aktif) {
                        val w = LocalWarnaKamera.current.tertutup
                        Lencana("Aktif", w.latar, w.teks)
                    }
                }
            }
            isi()
        }
    }
}

@Composable
private fun Isi(teks: String) {
    Text(teks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
