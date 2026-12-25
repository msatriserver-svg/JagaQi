package com.satriaweb.jagaqi

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayarUtama(k: Keadaan, aksi: Aksi, keSetelan: () -> Unit) {
    var lihatBoleh by rememberSaveable { mutableStateOf(true) }
    var terpilih by rememberSaveable { mutableStateOf<String?>(null) }
    var tanyaCabut by rememberSaveable { mutableStateOf(false) }
    val kini = waktuKini()
    val boleh = remember(k.daftar) { k.daftar.orEmpty().filter { it.diizinkan && !it.nonaktif } }
    val belum = remember(k.daftar) { k.daftar.orEmpty().filter { !it.diizinkan || it.nonaktif } }
    val tampil = remember(k.daftar, k.akses, lihatBoleh) {
        // Yang terakhir memakai kamera di atas; sisanya tetap urut nama
        (if (lihatBoleh) boleh else belum).sortedByDescending { a ->
            k.akses?.get(a.paket)?.let { if (it.berjalan) Long.MAX_VALUE else it.terakhir } ?: 0L
        }
    }
    val pesan = remember { SnackbarHostState() }
    LaunchedEffect(k.pesan) {
        k.pesan?.let { pesan.showSnackbar(it); aksi.pesanSelesai() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(pesan) },
    ) { tepi ->
        LazyColumn(
            Modifier.testTag("daftar"),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = tepi.calculateTopPadding() + 8.dp, bottom = tepi.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item("kepala") {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "JagaQi",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = keSetelan, modifier = Modifier.testTag("ke-setelan")) {
                        Icon(Icons.Filled.Settings, contentDescription = "Setelan")
                    }
                }
            }
            item("status") { KartuStatus(k, boleh.size, aksi.aturSaklar) }
            item("pemakaian") { KartuPemakaian(k, kini, aksi, keSetelan) { terpilih = it } }
            item("judul") {
                Column(Modifier.padding(top = 24.dp, bottom = 4.dp)) {
                    JudulBagian("Aplikasi yang meminta izin kamera")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = lihatBoleh,
                            onClick = { lihatBoleh = true },
                            label = { Text("Bisa pakai · ${boleh.size}") },
                            modifier = Modifier.testTag("saring-boleh"),
                        )
                        FilterChip(
                            selected = !lihatBoleh,
                            onClick = { lihatBoleh = false },
                            label = { Text("Belum diizinkan · ${belum.size}") },
                            modifier = Modifier.testTag("saring-belum"),
                        )
                    }
                    if (k.shizuku == StatusShizuku.SIAP) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (lihatBoleh && boleh.any { !it.sistem }) {
                                OutlinedButton(
                                    onClick = { tanyaCabut = true },
                                    enabled = !k.sibuk,
                                    modifier = Modifier.testTag("cabut-semua"),
                                ) { Text("Cabut semua izin") }
                            }
                            if (k.dicabut.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = aksi.pulihkanSemua,
                                    enabled = !k.sibuk,
                                    modifier = Modifier.testTag("pulihkan"),
                                ) { Text("Pulihkan ${k.dicabut.size} izin") }
                            }
                        }
                    }
                }
            }
            if (k.daftar == null) {
                item("memuat") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
                        Text("Membaca daftar aplikasi…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                    }
                }
            } else if (tampil.isEmpty()) {
                item("kosong") {
                    Text(
                        if (lihatBoleh) "Tidak ada aplikasi yang boleh memakai kamera." else "Tidak ada.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            kelompok("Dipasang sendiri", tampil.filter { !it.sistem }, k, kini) { terpilih = it }
            kelompok("Bawaan HP", tampil.filter { it.sistem }, k, kini) { terpilih = it }
        }
    }

    k.daftar?.firstOrNull { it.paket == terpilih }?.let { app ->
        LembarApp(app, k, kini, aksi) { terpilih = null }
    }
    if (tanyaCabut) {
        val jumlah = boleh.count { !it.sistem }
        AlertDialog(
            onDismissRequest = { tanyaCabut = false },
            title = { Text("Cabut izin kamera $jumlah aplikasi?") },
            text = {
                Text(
                    "Aplikasi yang sedang terbuka akan tertutup. Setelah ini tiap aplikasi harus meminta izin lagi. " +
                        "Aplikasi bawaan HP tidak disentuh, dan semuanya bisa dipulihkan dari JagaQi."
                )
            },
            confirmButton = {
                TextButton(onClick = { tanyaCabut = false; aksi.cabutSemua() }, modifier = Modifier.tagId("ya-cabut")) {
                    Text("Cabut")
                }
            },
            dismissButton = { TextButton(onClick = { tanyaCabut = false }) { Text("Batal") } },
        )
    }
}

/** Tanda untuk uji otomatis di jendela dialog, yang akarnya terpisah dari layar utama. */
@OptIn(ExperimentalComposeUiApi::class)
private fun Modifier.tagId(tag: String) = semantics { testTagsAsResourceId = true }.testTag(tag)

// ------------------------------------------------------------------ status & tombol besar

@Composable
private fun KartuStatus(k: Keadaan, jumlahBoleh: Int, aturSaklar: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val warnaKamera = LocalWarnaKamera.current
    val tertutup = k.tertutup == true
    val w = when {
        tertutup -> warnaKamera.tertutup
        k.sedangDipakai -> warnaKamera.dipakai
        else -> warnaKamera.terbuka
    }
    val latar by animateColorAsState(w.latar, label = "latar")
    val pemakai = remember(k.pemakai) { k.pemakai.joinToString(" dan ") { namaPemakai(ctx, it.paket, it.pasti) } }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(latar).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(w.tombol), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(if (tertutup) R.drawable.ic_kamera_mati else R.drawable.ic_kamera),
                contentDescription = null, tint = w.teksTombol, modifier = Modifier.size(28.dp),
            )
        }
        Column(
            Modifier.padding(top = 8.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                when {
                    tertutup -> "Kamera tertutup"
                    k.sedangDipakai -> "Kamera sedang dipakai"
                    k.tertutup == false -> "Kamera terbuka"
                    k.daftar == null -> "Memeriksa kamera…"
                    else -> "Kamera tidak sedang dipakai"
                },
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = w.teks,
            )
            Text(
                when {
                    tertutup && k.sedangDipakai && pemakai.isNotEmpty() ->
                        "$pemakai masih membuka kamera, tapi hanya mendapat gambar hitam."
                    tertutup -> "Semua aplikasi tidak bisa memotret atau merekam video, termasuk kamera bawaan."
                    k.sedangDipakai -> pemakai.ifEmpty { "Aplikasinya belum diketahui." }
                    k.daftar == null -> "Membaca daftar aplikasi…"
                    else -> "$jumlahBoleh aplikasi boleh memakainya."
                },
                style = MaterialTheme.typography.bodyLarge, color = w.teks,
            )
        }
        if (!k.adaSaklar) {
            Text(
                "HP ini tidak punya saklar untuk menutup kamera sekaligus. Cabut izin tiap aplikasi lewat daftar di bawah.",
                style = MaterialTheme.typography.bodyMedium, color = w.teks,
            )
            return@Column
        }
        Button(
            onClick = { aturSaklar(!tertutup) },
            enabled = !k.sibuk,
            colors = ButtonDefaults.buttonColors(containerColor = w.tombol, contentColor = w.teksTombol),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 56.dp).testTag("tombol-saklar"),
        ) {
            Text(
                if (tertutup) "Buka kembali kamera" else "Tutup semua akses kamera",
                style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            )
        }
        if (k.shizuku != StatusShizuku.SIAP) {
            Text(
                "Tombol ini membuka pengaturan HP. ${if (tertutup) "Nyalakan lagi" else "Matikan"} “Akses kamera” di sana, " +
                    "atau lewat ubin “Akses kamera” di panel cepat.",
                style = MaterialTheme.typography.bodyMedium, color = w.teks,
            )
        }
    }
}

// ------------------------------------------------------------------ siapa yang memakai

@Composable
private fun KartuPemakaian(k: Keadaan, kini: Long, aksi: Aksi, keSetelan: () -> Unit, pilih: (String) -> Unit) {
    val ctx = LocalContext.current
    // Hanya yang punya rincian yang bisa diketuk; aplikasi di Folder Aman misalnya tidak ada di daftar
    val dikenal = remember(k.daftar) { k.daftar.orEmpty().mapTo(HashSet()) { it.paket } }
    Column(Modifier.padding(top = 24.dp)) {
        JudulBagian("Terakhir memakai kamera", Modifier.padding(bottom = 10.dp))
        val akses = k.akses
        val terakhir = remember(akses) {
            akses.orEmpty().values.filter { it.berjalan || it.terakhir > 0 }
                .sortedByDescending { if (it.berjalan) Long.MAX_VALUE else it.terakhir }.take(4)
        }
        val ditolak = remember(akses) {
            akses.orEmpty().values.filter { it.ditolak > it.terakhir }.sortedByDescending { it.ditolak }.take(2)
        }
        when {
            terakhir.isNotEmpty() || ditolak.isNotEmpty() -> Kelompok(terakhir.size + ditolak.size) { i ->
                val a = terakhir.getOrNull(i) ?: ditolak[i - terakhir.size]
                val nama = remember(a.paket) { DaftarApp.nama(ctx, a.paket) }
                val kapan = if (i < terakhir.size) kataAkses(a, kini)
                else "Mencoba, tapi ditolak · ${waktuRelatif(a.ditolak, kini)}"
                BarisPemakaian(a.paket, nama, kapan, a.paket in dikenal, pilih)
            }
            akses != null -> Keterangan("Belum ada aplikasi yang tercatat memakai kamera.")
            k.catatan.isNotEmpty() -> Kelompok(minOf(4, k.catatan.size)) { i ->
                val c = k.catatan[i]
                val nama = remember(c.paket, c.pasti) { namaPemakai(ctx, c.paket, c.pasti) }
                val kapan = if (c.selesai == 0L) "Sedang berlangsung"
                else "${waktuRelatif(c.mulai, kini)} · ${lamanya(c.selesai - c.mulai)}"
                BarisPemakaian(c.paket, nama, kapan, c.paket in dikenal, pilih)
            }
            else -> Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Tanpa izin tambahan, Android hanya memberi tahu bahwa kamera menyala, bukan oleh siapa. " +
                            "Nama aplikasinya bisa dimunculkan lewat setelan, atau lihat langsung di halaman privasi HP.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.padding(top = 4.dp)) {
                        TextButton(onClick = keSetelan) { Text("Munculkan nama") }
                        TextButton(onClick = aksi.privasi) { Text("Privasi HP") }
                    }
                }
            }
        }
    }
}

private fun kataAkses(a: Akses, kini: Long) = when {
    a.berjalan -> "Sedang memakai kamera"
    else -> waktuRelatif(a.terakhir, kini)
}

@Composable
private fun Kelompok(jumlah: Int, baris: @Composable (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(jumlah) { i ->
            Box(Modifier.clip(bentukBaris(i, jumlah)).background(MaterialTheme.colorScheme.surfaceContainerLow)) { baris(i) }
        }
    }
}

@Composable
private fun BarisPemakaian(paket: String, nama: String, kapan: String, dikenal: Boolean, pilih: (String) -> Unit) {
    val ketuk = if (dikenal) Modifier.clickable { pilih(paket) } else Modifier.semantics(mergeDescendants = true) {}
    Row(
        Modifier.fillMaxWidth().then(ketuk).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonApp(paket, Modifier.size(32.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(nama, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(kapan, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Keterangan(teks: String) {
    Text(teks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// ------------------------------------------------------------------ daftar aplikasi

private fun LazyListScope.kelompok(
    judul: String, isi: List<AppKamera>, k: Keadaan, kini: Long, pilih: (String) -> Unit,
) {
    if (isi.isEmpty()) return
    item("judul-$judul") {
        Text(
            judul,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp),
        )
    }
    itemsIndexed(isi, key = { _, a -> a.paket }) { i, a ->
        Row(
            Modifier
                .padding(bottom = 2.dp)
                .fillMaxWidth()
                .clip(bentukBaris(i, isi.size))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .testTag("app-${a.paket}")
                .clickable { pilih(a.paket) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IkonApp(a.paket, Modifier.size(40.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(a.nama, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    kataApp(a, k.akses, kini),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (k.akses?.get(a.paket)?.berjalan == true) {
                val w = LocalWarnaKamera.current.dipakai
                Lencana("Dipakai", w.latar, w.teks)
            }
        }
    }
}

private fun kataApp(a: AppKamera, akses: Map<String, Akses>?, kini: Long): String {
    val c = akses?.get(a.paket)
    return when {
        a.nonaktif -> "Aplikasi dinonaktifkan"
        c != null && (c.berjalan || c.terakhir > 0) -> kataAkses(c, kini)
        !a.diizinkan -> "Harus minta izin dulu"
        akses != null -> "Boleh, belum tercatat memakai"
        else -> "Boleh memakai kamera"
    }
}

// ------------------------------------------------------------------ rincian satu aplikasi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LembarApp(a: AppKamera, k: Keadaan, kini: Long, aksi: Aksi, tutup: () -> Unit) {
    val c = k.akses?.get(a.paket)
    ModalBottomSheet(onDismissRequest = tutup, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IkonApp(a.paket, Modifier.size(52.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(a.nama, style = MaterialTheme.typography.titleLarge)
                    Text(
                        a.paket, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                buildString {
                    append(if (a.diizinkan) "Boleh memakai kamera." else "Belum boleh memakai kamera.")
                    if (c != null && (c.berjalan || c.terakhir > 0)) append(" Terakhir: ${kataAkses(c, kini)}.")
                    if (c != null && c.ditolak > 0) append(" Pernah ditolak: ${waktuRelatif(c.ditolak, kini)}.")
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            if (k.shizuku == StatusShizuku.SIAP) {
                Button(
                    onClick = { tutup(); if (a.diizinkan) aksi.cabut(a) else aksi.beri(a) },
                    enabled = !k.sibuk,
                    modifier = Modifier.fillMaxWidth().tagId("ubah-izin"),
                ) { Text(if (a.diizinkan) "Cabut izin kamera" else "Izinkan kamera") }
                if (!a.sistem) {
                    OutlinedButton(
                        onClick = { tutup(); aksi.hentikan(a) },
                        enabled = !k.sibuk,
                        modifier = Modifier.fillMaxWidth().tagId("hentikan"),
                    ) { Text("Hentikan aplikasi") }
                }
                TextButton(onClick = { aksi.infoAplikasi(a.paket) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka pengaturan aplikasi")
                }
            } else {
                Button(
                    onClick = { aksi.infoAplikasi(a.paket) },
                    modifier = Modifier.fillMaxWidth().tagId("info-aplikasi"),
                ) { Text("Buka pengaturan aplikasi") }
                Keterangan("Di sana pilih Izin, lalu Kamera, untuk ${if (a.diizinkan) "mencabut" else "memberi"} izinnya.")
            }
        }
    }
}
