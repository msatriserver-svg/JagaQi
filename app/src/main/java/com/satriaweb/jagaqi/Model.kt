package com.satriaweb.jagaqi

import android.app.Application
import android.os.Process
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

data class Keadaan(
    /** null = masih dimuat */
    val daftar: List<AppKamera>? = null,
    /** null = catatan sistem belum boleh dibaca */
    val akses: Map<String, Akses>? = null,
    val catatan: List<Catatan> = emptyList(),
    val sedangDipakai: Boolean = false,
    val pemakai: List<Pemakai> = emptyList(),
    /** null = keadaan saklar belum atau tidak terbaca */
    val tertutup: Boolean? = null,
    /** false = HP ini tidak punya saklar kamera */
    val adaSaklar: Boolean = true,
    val bolehPerkiraan: Boolean = false,
    val shizuku: StatusShizuku = StatusShizuku.TAK_TERPASANG,
    val pantau: Boolean = false,
    val dicabut: Set<String> = emptySet(),
    val sibuk: Boolean = false,
    val pesan: String? = null,
) {
    val bolehRiwayat: Boolean get() = akses != null
}

class Model(private val app: Application) : AndroidViewModel(app) {
    private val pengguna = Process.myUid() / 100_000
    private val setelan = Setelan(app)
    private val _k = MutableStateFlow(Keadaan(pantau = setelan.pantau, dicabut = setelan.dicabut))
    val k: StateFlow<Keadaan> = _k.asStateFlow()

    @Volatile
    private var kameraMenyala: Set<String> = emptySet()

    @Volatile
    private var menyalaSejak = 0L

    private val saatBiner = Shizuku.OnBinderReceivedListener { viewModelScope.launch { segarkan() } }
    private val saatPutus = Shizuku.OnBinderDeadListener { viewModelScope.launch { segarkan() } }
    private val saatIzin = Shizuku.OnRequestPermissionResultListener { _, _ ->
        viewModelScope.launch {
            segarkan()
            if (_k.value.shizuku == StatusShizuku.SIAP && !_k.value.bolehRiwayat) nyalakanRiwayat()
        }
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(saatBiner)
        Shizuku.addBinderDeadListener(saatPutus)
        Shizuku.addRequestPermissionResultListener(saatIzin)
        viewModelScope.launch(Dispatchers.IO) {
            BukuCatatan.muat(app)
            val ada = Saklar.didukung(app)
            _k.update { it.copy(adaSaklar = ada) }
        }
        viewModelScope.launch { BukuCatatan.isi.collect { isi -> _k.update { it.copy(catatan = isi) } } }
    }

    override fun onCleared() {
        Shizuku.removeBinderReceivedListener(saatBiner)
        Shizuku.removeBinderDeadListener(saatPutus)
        Shizuku.removeRequestPermissionResultListener(saatIzin)
    }

    /** Berjalan selama layar JagaQi terlihat. */
    suspend fun amati() = coroutineScope {
        // Pemantau yang seharusnya hidup tapi sempat dimatikan sistem
        if (setelan.pantau && !PantauService.hidup) PantauService.nyalakan(app)
        launch { muatDaftar() }
        launch {
            kameraAktif(app).collect { aktif ->
                if (aktif.isNotEmpty() && kameraMenyala.isEmpty()) menyalaSejak = System.currentTimeMillis()
                kameraMenyala = aktif
                segarkan()
            }
        }
        launch {
            while (true) {
                segarkan()
                delay(1_500)
            }
        }
    }

    private suspend fun segarkan() = withContext(Dispatchers.Default) {
        val akses = RiwayatSistem.baca(app)
        val menyala = kameraMenyala.isNotEmpty()
        // Pemantau lebih tahu kapan persisnya kamera mulai menyala
        val sejak = _k.value.catatan.firstOrNull { it.selesai == 0L }?.mulai ?: menyalaSejak
        val pemakai = if (menyala || akses.orEmpty().values.any { it.berjalan }) {
            Pelacak.cari(app, sejak, akses)
        } else {
            emptyList()
        }
        val tertutup = Saklar.tertutup(app)
        val shizuku = ShellShizuku.status(app)
        val bolehPerkiraan = Perkiraan.boleh(app)
        _k.update {
            it.copy(
                akses = akses,
                sedangDipakai = menyala || pemakai.isNotEmpty(),
                pemakai = pemakai,
                tertutup = tertutup,
                shizuku = shizuku,
                bolehPerkiraan = bolehPerkiraan,
            )
        }
    }

    private suspend fun muatDaftar(): List<AppKamera> = withContext(Dispatchers.IO) {
        val daftar = DaftarApp.muat(app)
        _k.update { it.copy(daftar = daftar) }
        daftar
    }

    fun pesan(teks: String?) = _k.update { it.copy(pesan = teks) }

    // ------------------------------------------------------------ perintah lewat Shizuku

    fun aturSaklar(tutup: Boolean) = kerjakan {
        val hasil = ShellShizuku.jalankan(Perintah.saklar(Saklar.pengguna(app), tutup))
        // Yang dipercaya keadaan nyatanya, bukan kode keluarnya
        var jadi = false
        for (i in 1..12) {
            jadi = withContext(Dispatchers.Default) { Saklar.tertutup(app) } == tutup
            if (jadi) break
            delay(150)
        }
        segarkan()
        if (!jadi) {
            pesan("HP menolak permintaan ini" + hasil.keluaran.take(160).let { if (it.isBlank()) "." else ": $it" })
        }
    }

    fun cabut(a: AppKamera) = ubahIzin(a, beri = false)

    fun beri(a: AppKamera) = ubahIzin(a, beri = true)

    private fun ubahIzin(a: AppKamera, beri: Boolean) = kerjakan {
        val hasil = ShellShizuku.jalankan(if (beri) Perintah.beri(pengguna, a.paket) else Perintah.cabut(pengguna, a.paket))
        val kini = muatDaftar().firstOrNull { it.paket == a.paket }
        when {
            kini?.diizinkan != beri -> {
                Log.w("JagaQi", "Izin ${a.paket} tidak berubah: $hasil")
                pesan("Izin ${a.nama} dikunci oleh sistem, tidak bisa diubah satu per satu.")
            }
            beri -> {
                simpanDicabut(setelan.dicabut - a.paket)
                pesan("${a.nama} boleh memakai kamera lagi.")
            }
            else -> pesan("Izin kamera ${a.nama} dicabut.")
        }
    }

    fun hentikan(a: AppKamera) = kerjakan {
        val hasil = ShellShizuku.jalankan(Perintah.hentikan(pengguna, a.paket))
        segarkan()
        pesan(if (hasil.sukses) "${a.nama} dihentikan." else "${a.nama} tidak bisa dihentikan.")
    }

    /** Mencabut izin kamera semua aplikasi yang dipasang sendiri; aplikasi bawaan dibiarkan. */
    fun cabutSemua() = kerjakan {
        val sasaran = muatDaftar().filter { it.diizinkan && !it.sistem }
        for (kelompok in sasaran.chunked(20)) {
            ShellShizuku.jalankan(kelompok.joinToString(" ; ") { Perintah.cabut(pengguna, it.paket) }, 60_000)
        }
        val masih = muatDaftar().filter { it.diizinkan }.map { it.paket }.toSet()
        val berhasil = sasaran.filter { it.paket !in masih }
        simpanDicabut(setelan.dicabut + berhasil.map { it.paket })
        val gagal = sasaran.size - berhasil.size
        pesan("Izin kamera ${berhasil.size} aplikasi dicabut." + if (gagal > 0) " $gagal tidak bisa dicabut." else "")
    }

    fun pulihkanSemua() = kerjakan {
        val sasaran = setelan.dicabut
        val terpasang = muatDaftar().map { it.paket }.toSet()
        for (kelompok in sasaran.filter { it in terpasang }.chunked(20)) {
            ShellShizuku.jalankan(kelompok.joinToString(" ; ") { Perintah.beri(pengguna, it) }, 60_000)
        }
        val boleh = muatDaftar().filter { it.diizinkan }.map { it.paket }.toSet()
        val belum = sasaran.filter { it in terpasang && it !in boleh }.toSet()
        simpanDicabut(belum)
        pesan("Izin kamera ${sasaran.count { it in boleh }} aplikasi dipulihkan.")
    }

    fun nyalakanRiwayat() = kerjakan {
        val hasil = ShellShizuku.jalankan(Perintah.izinRiwayat(pengguna, app.packageName))
        segarkan()
        if (!_k.value.bolehRiwayat) {
            Log.w("JagaQi", "Izin riwayat gagal: $hasil")
            pesan("HP menolak izin catatan sistem. Coba lewat komputer.")
        }
    }

    private fun simpanDicabut(baru: Set<String>) {
        setelan.dicabut = baru
        _k.update { it.copy(dicabut = baru) }
    }

    private fun kerjakan(tugas: suspend () -> Unit) {
        if (_k.value.sibuk) return
        _k.update { it.copy(sibuk = true) }
        viewModelScope.launch {
            try {
                tugas()
            } catch (e: IllegalArgumentException) {
                pesan(e.message)
            } finally {
                _k.update { it.copy(sibuk = false) }
            }
        }
    }

    // ------------------------------------------------------------ pemantau

    fun aturPantau(nyala: Boolean) {
        setelan.pantau = nyala
        _k.update { it.copy(pantau = nyala) }
        if (nyala) {
            if (!PantauService.nyalakan(app)) pesan("Pemantau tidak bisa dinyalakan di HP ini.")
        } else {
            PantauService.matikan(app)
        }
    }

    fun hapusCatatan() {
        viewModelScope.launch(Dispatchers.IO) { BukuCatatan.hapus(app) }
    }
}
