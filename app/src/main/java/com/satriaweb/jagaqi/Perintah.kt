package com.satriaweb.jagaqi

import android.Manifest

/** Perintah setingkat ADB. Semuanya bisa dibatalkan dan tidak menyentuh data aplikasi lain. */
object Perintah {
    private val polaPaket = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)*")

    /** [pengguna] dari [Saklar.pengguna]. */
    fun saklar(pengguna: List<Int>, tutup: Boolean) = pengguna.joinToString(" ; ") {
        "cmd sensor_privacy ${if (tutup) "enable" else "disable"} $it camera"
    }

    fun cabut(pengguna: Int, paket: String) =
        "cmd package revoke --user $pengguna ${aman(paket)} ${Manifest.permission.CAMERA}"

    fun beri(pengguna: Int, paket: String) =
        "cmd package grant --user $pengguna ${aman(paket)} ${Manifest.permission.CAMERA}"

    fun hentikan(pengguna: Int, paket: String) =
        "cmd activity force-stop --user $pengguna ${aman(paket)}"

    fun izinRiwayat(pengguna: Int, paket: String) =
        "cmd package grant --user $pengguna ${aman(paket)} ${RiwayatSistem.IZIN}"

    /** Untuk disalin pengguna ke komputer. */
    fun adbRiwayat(paket: String) = "adb shell pm grant ${aman(paket)} ${RiwayatSistem.IZIN}"

    /** Nama paket ikut masuk ke baris perintah shell, jadi pastikan memang nama paket. */
    fun aman(paket: String): String {
        require(polaPaket.matches(paket)) { "Nama paket tidak wajar: $paket" }
        return paket
    }
}
