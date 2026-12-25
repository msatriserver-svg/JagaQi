# JagaQi

Penjaga kamera untuk HP Android: lihat aplikasi mana yang **bisa** dan **sedang** memakai kamera, lalu tutup semuanya sekaligus.

Tidak punya izin internet dan tidak meminta izin kamera. Keduanya dijaga otomatis: build gagal kalau salah satunya muncul.
Butuh Android 12 ke atas, karena saklar kamera milik sistem baru ada sejak versi itu.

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
- **Shizuku** adalah aplikasi terpisah yang meminjamkan kemampuan setingkat ADB.

## Cara kerjanya

- Menutup kamera memakai saklar “Akses kamera” milik Android, sama dengan yang ada di panel cepat. Aplikasi yang sedang
  merekam langsung mendapat gambar hitam atau diputus, termasuk kamera bawaan.
- Kamera yang menyala diketahui dari `CameraManager.AvailabilityCallback`; pemakainya dari AppOps, sumber yang sama dengan
  Dasbor Privasi Android.
- Pemantauan di latar belakang mati secara bawaan. Catatannya hanya disimpan di HP.

## Batasnya

- Aplikasi biasa tidak boleh mematikan kamera sendiri sejak Android 11, jadi tanpa Shizuku harus lewat halaman pengaturan.
- Nama yang bertanda “Kemungkinan” adalah tebakan dari aplikasi yang sedang tampil di layar.
- Izin beberapa aplikasi bawaan dikunci pabrik dan tidak bisa dicabut satu per satu; saklar utama tetap berlaku untuknya.

## Membangun

```bash
./gradlew :app:assembleRelease      # APK belum ditandatangani
./gradlew :app:testDebugUnitTest    # uji unit
```

Setiap push diuji di emulator Android 12 sampai 17 (`uji/uji.py`): APK rilis dikendalikan lewat adb, sementara aplikasi umpan
membuka kamera sungguhan untuk membuktikan gambarnya benar-benar hilang saat kamera ditutup.

## Lisensi

GPL-3.0. Memakai [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) dan Jetpack Compose.
