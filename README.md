# JagaQi

Penjaga kamera untuk HP Android: lihat aplikasi mana yang **bisa** dan **sedang** memakai kamera, lalu tutup semuanya sekaligus.

Tidak punya izin internet dan tidak meminta izin kamera. Keduanya dijaga otomatis: build gagal kalau salah satunya muncul.
Butuh Android 12 ke atas, karena saklar kamera milik sistem baru ada sejak versi itu.

## Unduh

**[JagaQi.apk](https://github.com/msatriserver-svg/JagaQi/releases/latest/download/JagaQi.apk)** (rilis terbaru). Buka
berkasnya di HP, lalu izinkan peramban memasang aplikasi dari sumber ini kalau diminta.

## Yang bisa dilakukan

| | Langsung | Akses penggunaan | Catatan sistem | Shizuku |
|---|:---:|:---:|:---:|:---:|
| Daftar aplikasi yang boleh memakai kamera | ✓ | ✓ | ✓ | ✓ |
| Tahu kamera sedang menyala | ✓ | ✓ | ✓ | ✓ |
| Tahu siapa yang memakainya | – | dugaan | pasti | pasti |
| Waktu terakhir dan percobaan yang ditolak | – | – | ✓ | ✓ |
| Tutup semua akses kamera | dua ketuk¹ | dua ketuk¹ | dua ketuk¹ | sekali ketuk |
| Cabut izin per aplikasi atau sekaligus, lalu pulihkan | lewat pengaturan | lewat pengaturan | lewat pengaturan | ✓ |

¹ JagaQi membuka halaman pengaturan HP, lalu “Akses kamera” dimatikan di sana.

- **Akses penggunaan** dinyalakan di pengaturan HP (JagaQi → Setelan → Akses penggunaan).
- **Catatan sistem** dinyalakan sekali lewat komputer dan tetap berlaku setelah HP dimulai ulang:
  `adb shell pm grant com.satriaweb.jagaqi android.permission.GET_APP_OPS_STATS`
- **Shizuku** adalah aplikasi terpisah yang meminjamkan kemampuan setingkat ADB. Lihat [cara memasangnya](#shizuku).

## Cara kerjanya

- Menutup kamera memakai saklar “Akses kamera” milik Android, sama dengan yang ada di panel cepat. Aplikasi yang sedang
  merekam langsung mendapat gambar hitam atau diputus, termasuk kamera bawaan.
- Keadaan saklarnya dibaca dengan menanyakan ke AppOps apakah aplikasi yang punya izin kamera sedang diabaikan. Android
  tidak menyediakan cara langsung untuk aplikasi biasa.
- Kamera yang menyala diketahui dari `CameraManager.AvailabilityCallback`; pemakainya dari AppOps, sumber yang sama dengan
  Dasbor Privasi Android.
- Pemantauan di latar belakang mati secara bawaan. Catatannya hanya disimpan di HP.

## Batasnya

- Android tidak mengizinkan aplikasi biasa menutup kamera sendiri, jadi tanpa Shizuku harus lewat halaman pengaturan.
- Nama yang bertanda “Kemungkinan” adalah tebakan dari aplikasi yang sedang tampil di layar.
- Izin beberapa aplikasi bawaan dikunci pabrik dan tidak bisa dicabut satu per satu; saklar utama tetap berlaku untuknya.
- Selama kamera tertutup, fitur lain yang memakai kamera ikut berhenti: panggilan video, pindai QR, dan di sebagian HP buka
  kunci dengan wajah.
- Yang ditutup hanya kamera. Mikrofon punya saklar sendiri di panel cepat.
- Kalau ada aplikasi yang membuka kamera selagi tertutup, Android sendiri menawarkan untuk membuka blokirnya. Pilih Batal
  supaya tetap tertutup; kalau dibuka, berlaku untuk semua aplikasi.
- Aplikasi di profil kerja tidak tampil di daftar, tapi ikut tertutup oleh saklar utama. Folder Aman milik Samsung mestinya
  sama, tapi belum dicoba di HP-nya.

## Shizuku

Tidak wajib. Gunanya supaya kamera bisa ditutup sekali ketuk dan izin tiap aplikasi bisa dicabut langsung dari JagaQi.

1. Pasang dari [shizuku.rikka.app](https://shizuku.rikka.app/) dan jalankan sesuai petunjuk di aplikasinya. Setelah HP
   dimulai ulang, Shizuku perlu dijalankan lagi.
2. Buka JagaQi → Setelan → Shizuku → Hubungkan. Kalau tulisannya “belum tersambung” padahal Shizuku sudah berjalan, ketuk
   Sambungkan ulang.

Shizuku resmi terakhir (13.6.0, Mei 2025) punya beberapa masalah di Android 17
([#2681](https://github.com/RikkaApps/Shizuku/issues/2681), [#2800](https://github.com/RikkaApps/Shizuku/issues/2800),
[#2869](https://github.com/RikkaApps/Shizuku/issues/2869)). Ada lanjutannya dari pihak lain,
[thedjchi/Shizuku](https://github.com/thedjchi/Shizuku), yang mendukung Android 17. Di emulator Android 17 keduanya
tersambung ke JagaQi, yang resmi setelah Sambungkan ulang. Yang mana pun dipakai, ingat bahwa aplikasi ini memegang
kemampuan setingkat ADB, jadi pasang hanya kalau percaya pada pembuatnya.

## Membangun

```bash
./gradlew :app:assembleRelease      # APK belum ditandatangani
./gradlew :app:testDebugUnitTest    # uji unit
```

Setiap push diuji di emulator Android 12 sampai 17 (`uji/uji.py`): APK rilis dikendalikan lewat adb, sementara aplikasi umpan
membuka kamera sungguhan untuk membuktikan gambarnya benar-benar hilang saat kamera ditutup.

## Lisensi

GPL-3.0. Memakai [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) dan Jetpack Compose.
