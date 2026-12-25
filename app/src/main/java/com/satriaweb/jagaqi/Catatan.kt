package com.satriaweb.jagaqi

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** Satu kejadian kamera menyala yang dicatat pemantau. [selesai] 0 = masih berlangsung, [paket] kosong = tak diketahui. */
data class Catatan(val mulai: Long, val selesai: Long, val paket: String, val pasti: Boolean) {
    fun baris() = "$mulai\t$selesai\t$paket\t${if (pasti) 1 else 0}"

    companion object {
        fun dari(baris: String): Catatan? {
            val b = baris.split('\t')
            if (b.size != 4) return null
            return Catatan(b[0].toLongOrNull() ?: return null, b[1].toLongOrNull() ?: return null, b[2], b[3] == "1")
        }
    }
}

/** Tambah atau ganti (kunci: waktu mulai), terbaru di depan, paling banyak [maks]. */
fun List<Catatan>.dengan(c: Catatan, maks: Int = 200): List<Catatan> =
    (listOf(c) + filter { it.mulai != c.mulai }).sortedByDescending { it.mulai }.take(maks)

/** Catatan pemantau, hanya di penyimpanan lokal aplikasi. */
object BukuCatatan {
    private const val BERKAS = "catatan.tsv"
    private val _isi = MutableStateFlow<List<Catatan>>(emptyList())
    val isi: StateFlow<List<Catatan>> = _isi.asStateFlow()
    private var termuat = false

    @Synchronized
    fun muat(ctx: Context) {
        if (termuat) return
        termuat = true
        val berkas = File(ctx.filesDir, BERKAS)
        if (!berkas.exists()) return
        _isi.value = runCatching { berkas.readLines().mapNotNull { Catatan.dari(it) } }.getOrDefault(emptyList())
            // Kejadian yang terputus karena proses mati: akhirnya tidak diketahui
            .map { if (it.selesai == 0L) it.copy(selesai = it.mulai) else it }
    }

    @Synchronized
    fun simpan(ctx: Context, c: Catatan) {
        muat(ctx)
        _isi.value = _isi.value.dengan(c)
        tulis(ctx)
    }

    @Synchronized
    fun hapus(ctx: Context) {
        termuat = true
        _isi.value = _isi.value.filter { it.selesai == 0L }
        tulis(ctx)
    }

    private fun tulis(ctx: Context) {
        runCatching {
            val sementara = File(ctx.filesDir, "$BERKAS.baru")
            sementara.writeText(_isi.value.joinToString("\n") { it.baris() })
            check(sementara.renameTo(File(ctx.filesDir, BERKAS)))
        }.onFailure { Log.w("JagaQi", "Catatan gagal disimpan", it) }
    }
}
