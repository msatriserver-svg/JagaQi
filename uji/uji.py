#!/usr/bin/env python3
"""Uji menyeluruh JagaQi di emulator yang sudah menyala (dijalankan GitHub Actions, lihat emulator.sh).

Yang diuji APK rilis (sudah lewat R8), dikendalikan dari luar lewat adb seperti tangan pengguna.
Aplikasi umpan membuka kamera sungguhan dan melaporkan terang gambarnya, jadi terlihat apakah
kamera benar-benar tertutup. Tangkapan layar dan ringkasan disimpan di hasil/.
"""
import os
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PAKET = "com.satriaweb.jagaqi"
UMPAN = "com.satriaweb.umpan"
SHIZUKU = "moe.shizuku.privileged.api"
# Sama seperti ikonnya diketuk di layar utama HP
BUKA = f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n {PAKET}/.MainActivity"
HASIL = pathlib.Path("hasil")
APK = pathlib.Path(os.environ.get("DIR_APK", "apk-uji"))
API = 0
ringkasan = []


class Gagal(Exception):
    pass


class Lewati(Exception):
    pass


# ---------------------------------------------------------------- adb & layar

def adb(*arg, t=60):
    r = subprocess.run(["adb", *arg], capture_output=True, text=True, timeout=t, errors="replace")
    return (r.stdout + r.stderr).strip()


def sh(perintah, t=60):
    return adb("shell", perintah, t=t)


class Simpul:
    def __init__(self, n):
        self.teks = n.get("text") or ""
        self.id = (n.get("resource-id") or "").split("/")[-1]
        self.desk = n.get("content-desc") or ""
        self.paket = n.get("package") or ""
        self.centang = n.get("checked") == "true"
        self.bisa_centang = n.get("checkable") == "true"
        k = [int(x) for x in re.findall(r"-?\d+", n.get("bounds") or "0 0 0 0")]
        self.kiri, self.atas, self.kanan, self.bawah = k
        self.tengah = ((k[0] + k[2]) // 2, (k[1] + k[3]) // 2)


def pohon():
    for _ in range(6):
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml")
        x = adb("exec-out", "cat", "/sdcard/u.xml")
        if "<hierarchy" in x:
            try:
                semua = [Simpul(n) for n in ET.fromstring(x[x.find("<?xml"):]).iter("node")]
            except ET.ParseError:
                continue
            # Emulator lambat kadang memunculkan "System UI isn't responding"
            macet = [s for s in semua if s.id == "aerr_wait"]
            if macet:
                sh("input tap %d %d" % macet[0].tengah)
                time.sleep(1)
                continue
            return semua
        time.sleep(0.5)
    return []


def cocok(s, teks=None, id=None):
    if id is not None and s.id != id:
        return False
    return teks is None or re.search(teks, s.teks) or re.search(teks, s.desk)


def cari(teks=None, id=None, detik=8, gulir=0, wajib=True):
    """Simpul pertama yang cocok; menunggu sampai [detik], lalu menggulir ke bawah sampai [gulir] kali."""
    batas = time.time() + detik
    while True:
        ada = [s for s in pohon() if cocok(s, teks, id)]
        if ada:
            return ada[0]
        if time.time() > batas:
            if gulir <= 0:
                break
            gulir -= 1
            geser()
    if wajib:
        raise Gagal(f"tidak ketemu di layar: {teks or id}; yang tampil: {[s.teks for s in pohon() if s.teks][:25]}")
    return None


def geser(naik=False):
    w, h = ukuran()
    a, b = int(h * 0.75), int(h * 0.30)
    if naik:
        a, b = b, a
    sh(f"input swipe {w // 2} {a} {w // 2} {b} 250")
    time.sleep(0.6)


def ukuran():
    u = re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1]
    return int(u[0]), int(u[1])


def ketuk(teks=None, id=None, **kw):
    s = cari(teks, id, **kw)
    sh("input tap %d %d" % s.tengah)
    time.sleep(0.7)
    return s


def gambar(nama):
    r = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60)
    (HASIL / f"{nama}.png").write_bytes(r.stdout)


def tunggu(uji, detik, pesan):
    batas = time.time() + detik
    while time.time() < batas:
        r = uji()
        if r:
            return r
        time.sleep(0.4)
    raise Gagal(pesan() if callable(pesan) else pesan)


def di_depan():
    return "\n".join(re.findall(r"(?:topResumedActivity|mResumedActivity|ResumedActivity:).*", sh("dumpsys activity activities")))


def buka_jagaqi():
    sh(BUKA)
    cari("^JagaQi$", detik=20)


def ke_beranda():
    """Kembali ke layar utama JagaQi, posisi paling atas."""
    sh(BUKA)
    for _ in range(8):
        semua = pohon()
        if any(s.id == "kembali" for s in semua):
            sh("input keyevent 4")
        elif any(s.id == "tombol-saklar" for s in semua) and any(s.teks == "JagaQi" for s in semua):
            return
        else:
            geser(naik=True)
    raise Gagal("tidak bisa kembali ke beranda JagaQi")


# ---------------------------------------------------------------- keadaan nyata sistem (bukan kata JagaQi)

def saklar(tutup):
    # Di Android 12 tiap profil punya saklar sendiri
    pengguna = re.findall(r"UserInfo\{(\d+):", sh("pm list users")) if API < 33 else ["0"]
    keluaran = sh(" ; ".join(f"cmd sensor_privacy {'enable' if tutup else 'disable'} {p} camera" for p in pengguna))
    if keluaran:
        print("   sensor_privacy:", keluaran)


def kamera_tertutup():
    """Menurut sistem: AppOps membatasi kamera untuk semua aplikasi."""
    d = sh("dumpsys sensor_privacy")
    # Format berbeda tiap versi, jadi dicari blok sensor kamera (id 2) dan nilainya
    d = re.sub(r"\s+", " ", d)
    if API >= 33:
        m = re.search(r"sensor=(?:2|CAMERA).{0,160}?state_type=(\w+)", d) or re.search(r"[Cc]amera.{0,200}?state(?:_type)?[=:] ?(\w+)", d)
        if m:
            return m.group(1) in ("1", "ENABLED", "true")
    m = re.search(r"sensor=(?:2|CAMERA) is_enabled=(\w+)", d) or re.search(r"is_enabled=(\w+) .{0,60}?sensor=(?:2|CAMERA)", d)
    if m:
        return m.group(1) == "true"
    return None


def izin_kamera(paket):
    m = re.search(r"android\.permission\.CAMERA: granted=(\w+)", sh(f"dumpsys package {paket}"))
    return m and m.group(1) == "true"


def log_umpan():
    return [b.split("UMPAN", 1)[1].split(":", 1)[1].strip() for b in adb("logcat", "-d", "-s", "UMPAN:I").splitlines() if "UMPAN" in b and ":" in b.split("UMPAN", 1)[1]]


def buka_umpan(pengguna=0):
    sh(f"am force-stop {UMPAN}")
    time.sleep(1.2)
    adb("logcat", "-c")
    sh(f"am start --user {pengguna} -W -n {UMPAN}/.UmpanActivity")


def terang():
    n = [int(m.group(1)) for b in log_umpan() if (m := re.match(r"terang=(\d+)", b))]
    return n[-1] if n else None


def notifikasi():
    """Judul dan isi notifikasi JagaQi menurut sistem."""
    d = sh("dumpsys notification --noredact")
    for blok in re.split(r"(?=NotificationRecord\()", d):
        if f"pkg={PAKET}" in blok[:300]:
            j = re.search(r"android\.title=String \((.*?)\)\s*$", blok, re.M)
            t = re.search(r"android\.text=String \((.*?)\)\s*$", blok, re.M)
            if j and t:
                return f"{j.group(1)} | {t.group(1)}"
    return ""


def latar_hidup():
    d = sh(f"dumpsys activity services {PAKET}")
    return "PantauService" in d and "isForeground=true" in d


# ---------------------------------------------------------------- langkah uji

def uji_buka():
    buka_jagaqi()
    cari("^Kamera terbuka$", detik=15)
    s = cari(r"^\d+ aplikasi boleh memakainya", detik=15)
    gambar("01-beranda")
    cari("^Umpan Uji$", gulir=6)
    gambar("02-daftar")
    return s.teks


def uji_saklar_terbaca():
    ke_beranda()
    saklar(True)
    cari("^Kamera tertutup$", detik=8)
    nyata = kamera_tertutup()
    gambar("03-tertutup")
    saklar(False)
    cari("^Kamera terbuka$", detik=8)
    if nyata is None:
        print("   catatan: format dumpsys sensor_privacy tidak dikenali")
        print(sh("dumpsys sensor_privacy")[:1500])
    return f"dumpsys saat tertutup: {nyata}, saat terbuka: {kamera_tertutup()}"


def ketuk_di_halaman(foto=False, keluar="back"):
    """Tombol JagaQi tanpa Shizuku: membuka halaman HP, lalu saklarnya diketuk di sana. Hasilnya nama halamannya."""
    ke_beranda()
    ketuk(id="tombol-saklar")
    tunggu(lambda: PAKET not in di_depan() and di_depan(), 10, "halaman sistem tidak terbuka")
    time.sleep(2.5)
    nama = re.search(r"(\S+/\S+)", di_depan())
    if foto:
        gambar("04-halaman-sistem")
    k = cari(r"(?i)^(allow )?camera access$|^use camera$|^camera$", detik=4, gulir=3, wajib=False)
    if not k:
        teks = [s.teks for s in pohon() if s.teks][:30]
        sh("input keyevent 4")
        raise Gagal(f"saklar kamera tidak ada di {nama and nama.group(1)}: {teks}")
    sh("input tap %d %d" % k.tengah)
    time.sleep(1.5)
    if foto:
        gambar("05-setelah-diketuk")
    sh(f"input keyevent {3 if keluar == 'home' else 4}")
    time.sleep(1)
    return nama and nama.group(1)


def uji_halaman_sistem():
    """Tanpa Shizuku: saklar diketuk di halaman HP, JagaQi ikut berubah."""
    nama = ketuk_di_halaman(foto=True, keluar="home")
    ke_beranda()  # ikonnya harus membuka JagaQi, bukan halaman pengaturan tadi
    cari("^Kamera tertutup$", detik=8)
    saklar(False)
    cari("^Kamera terbuka$", detik=8)
    return nama


def uji_pantau():
    ke_beranda()
    ketuk(id="ke-setelan")
    gambar("06-setelan")
    ketuk(id="pantau", gulir=5)
    if API >= 33:
        ketuk("(?i)^allow$", detik=10)
    tunggu(latar_hidup, 10, "layanan pemantau tidak berjalan")
    tunggu(notifikasi, 10, "notifikasi pemantau tidak ada")
    gambar("07-pantau")
    return notifikasi()


def uji_nama(tingkat, harapan):
    def jalan():
        buka_umpan()
        tunggu(lambda: terang() is not None, 25, lambda: f"umpan tidak mendapat gambar: {log_umpan()[-5:]}")
        tunggu(lambda: re.search(harapan, notifikasi()), 12, lambda: f"notifikasi: {notifikasi()!r}, seharusnya {harapan}")
        n = notifikasi()
        gambar(f"08-umpan-{tingkat}")
        sh(f"am force-stop {UMPAN}")
        tunggu(lambda: "tidak sedang dipakai" in notifikasi(), 10, lambda: f"notifikasi tidak kembali: {notifikasi()!r}")
        return n
    return jalan


def uji_nama_dasar():
    return uji_nama("dasar", r"sedang dipakai \| Aplikasinya belum diketahui")()


def uji_nama_dugaan():
    sh(f"appops set {PAKET} GET_USAGE_STATS allow")
    return uji_nama("dugaan", r"sedang dipakai \| Kemungkinan Umpan Uji")()


def uji_nama_pasti():
    keluaran = sh(f"pm grant {PAKET} android.permission.GET_APP_OPS_STATS")
    if keluaran:
        raise Gagal(f"pm grant: {keluaran}")
    return uji_nama("pasti", r"sedang dipakai \| Umpan Uji")()


def uji_benar_benar_tertutup():
    """Inti janji JagaQi: aplikasi yang sedang merekam langsung kehilangan gambar."""
    buka_umpan()
    sebelum = tunggu(terang, 25, lambda: f"umpan tidak mendapat gambar: {log_umpan()[-5:]}")
    if sebelum <= 20:
        raise Lewati(f"gambar emulator memang gelap ({sebelum})")
    adb("logcat", "-c")
    saklar(True)

    def gelap():
        b = log_umpan()
        if any(x.startswith(("PUTUS", "GALAT")) for x in b):
            return "diputus: " + b[-1]
        return terang() is not None and terang() <= 20 and f"terang {sebelum} -> {terang()}"

    try:
        cara = tunggu(gelap, 12, lambda: f"masih mendapat gambar: {log_umpan()[-3:]}")
        # Pemantau harus tahu sendiri saat saklar diubah dari luar JagaQi
        tunggu(lambda: "Kamera tertutup" in notifikasi(), 6, lambda: f"notifikasi tidak ikut berubah: {notifikasi()!r}")
        gambar("09-umpan-tertutup")
    finally:
        saklar(False)
        sh(f"am force-stop {UMPAN}")
    tunggu(lambda: "tidak sedang dipakai" in notifikasi(), 10, lambda: f"notifikasi tidak kembali: {notifikasi()!r}")
    return cara


def tolak_tawaran():
    """Selagi tertutup, Android menawarkan membuka blokir tiap kali ada yang memulai kamera."""
    if "SensorUseStarted" in di_depan():
        gambar("09-tawaran-android")
        batal = cari(id="button2", detik=3, wajib=False) or cari("(?i)^cancel$", detik=1, wajib=False)
        if batal:
            sh("input tap %d %d" % batal.tengah)
        time.sleep(1)


def lihat_umpan(pengguna):
    """Buka umpan lalu tunggu hasilnya: "terang=..." atau pesan galat bila kameranya tidak didapat."""
    def hasil():
        b = log_umpan()
        if any(x.startswith(("PUTUS", "GALAT")) for x in b):
            return b[-1]
        # Beberapa bingkai pertama bisa gelap, jadi jangan langsung dipercaya
        if sum(x.startswith("terang=") for x in b) >= 4:
            return f"terang={terang()}"
        tolak_tawaran()  # umpan mulai lagi setelah dialognya ditutup
        return None

    buka_umpan(pengguna)
    r = tunggu(hasil, 45, lambda: f"umpan di profil {pengguna} tidak melapor: {log_umpan()[-5:]}; {di_depan()}")
    # Di Android 12 tawarannya muncul terus selama umpan hidup dan bisa menutupi JagaQi
    sh(f"am force-stop {UMPAN}")
    time.sleep(2)
    tolak_tawaran()
    return r


def bergambar(hasil):
    return hasil.startswith("terang=") and int(hasil[7:]) > 20


def coba_profil_lain(ganti_saklar):
    """Aplikasi di profil kerja (setara Folder Aman) ikut kehilangan kamera, dan mendapatkannya lagi setelah dibuka."""
    m = re.search(r"id (\d+)", sh("pm create-user --profileOf 0 --managed Uji"))
    if not m:
        raise Lewati("profil kerja tidak bisa dibuat di emulator ini")
    p = m.group(1)
    try:
        sh(f"am start-user -w {p}; pm install-existing --user {p} {UMPAN}; pm grant --user {p} {UMPAN} android.permission.CAMERA")
        for _ in range(5):  # layanan kamera perlu waktu untuk mengenali profil baru
            awal = lihat_umpan(p)
            if bergambar(awal):
                break
            time.sleep(3)
        else:
            raise Gagal(f"umpan di profil {p} tidak mendapat gambar sebelum ditutup: {awal}")
        ganti_saklar()
        tunggu(kamera_tertutup, 8, "saklar tidak tertutup")
        tutup = lihat_umpan(p)
        if bergambar(tutup):
            raise Gagal(f"umpan di profil {p} masih mendapat gambar setelah ditutup: {tutup}")
        ganti_saklar()
        tunggu(lambda: kamera_tertutup() is False, 8, "saklar tidak terbuka lagi")
        lagi = lihat_umpan(p)
        if not bergambar(lagi):
            raise Gagal(f"umpan di profil {p} tidak mendapat gambar setelah dibuka lagi: {lagi}")
        return f"profil {p}: {awal} -> {tutup} -> {lagi}"
    finally:
        saklar(False)
        sh(f"am force-stop {UMPAN}; pm remove-user {p}")


def uji_profil_lain():
    return coba_profil_lain(ketuk_di_halaman)


def uji_profil_sekali_ketuk():
    if status.get("uji_shizuku") != "LULUS":
        raise Lewati("Shizuku tidak tersambung")

    def sekali_ketuk():
        ke_beranda()
        ketuk(id="tombol-saklar")
        time.sleep(1)

    return coba_profil_lain(sekali_ketuk)


def uji_beranda_catatan():
    ke_beranda()
    cari("^Terakhir memakai kamera$")
    cari("^Umpan Uji$", detik=6)
    gambar("10-catatan-sistem")


def uji_shizuku():
    berkas = APK / "shizuku.apk"
    if not berkas.exists():
        raise Lewati("tanpa APK Shizuku")
    keluaran = adb("install", "-r", str(berkas), t=120)
    if "Success" not in keluaran:
        raise Gagal(f"pasang Shizuku: {keluaran}")
    dasar = re.search(r"package:(.*)/base\.apk", sh(f"pm path {SHIZUKU}")).group(1)
    abi = sh("getprop ro.product.cpu.abi")
    mulai = sh(f"{dasar}/lib/{abi}/libshizuku.so", t=60)
    print("   ", mulai.replace("\n", "\n    ")[-600:])
    ke_beranda()
    ketuk(id="ke-setelan")
    cara = "tersambung sendiri"
    if not cari(id="hubungkan", detik=8, gulir=4, wajib=False):
        # Shizuku 13.6.0 di Android 17 hanya menyapa aplikasi yang baru dibuka
        gambar("11-belum-tersambung")
        lama = sh(f"pidof {PAKET}")
        ketuk(id="sambung-ulang")
        tunggu(lambda: sh(f"pidof {PAKET}") not in ("", lama), 15, "JagaQi tidak dimulai ulang")
        cari("^JagaQi$", detik=20)
        ke_beranda()
        ketuk(id="ke-setelan")
        cari(id="hubungkan", detik=10, gulir=4)
        cara = "perlu Sambungkan ulang"
    ketuk(id="hubungkan")
    gambar("11-izin-shizuku")
    ketuk("(?i)^allow all the time$|^allow$", detik=15)
    ke_beranda()
    ketuk(id="ke-setelan")
    cari("^Tersambung", detik=15, gulir=4)
    gambar("12-shizuku-tersambung")
    return cara


def uji_sekali_ketuk():
    if status.get("uji_shizuku") != "LULUS":
        raise Lewati("Shizuku tidak tersambung")
    ke_beranda()
    ketuk(id="tombol-saklar")
    cari("^Kamera tertutup$", detik=10)
    nyata = kamera_tertutup()
    if nyata is False:
        raise Gagal("JagaQi bilang tertutup, sistem bilang terbuka")
    gambar("13-tertutup-shizuku")
    ketuk(id="tombol-saklar")
    cari("^Kamera terbuka$", detik=10)
    return f"dumpsys: {nyata}"


def uji_cabut_satu():
    if status.get("uji_shizuku") != "LULUS":
        raise Lewati("Shizuku tidak tersambung")
    ke_beranda()
    ketuk(id=f"app-{UMPAN}", gulir=5)
    cari("^Cabut izin kamera$", detik=8)
    gambar("14-rincian")
    ketuk("^Cabut izin kamera$")
    tunggu(lambda: izin_kamera(UMPAN) is False, 10, "izin tidak tercabut")
    ke_beranda()
    ketuk(id="saring-belum", gulir=3)
    ketuk(id=f"app-{UMPAN}", gulir=8)
    ketuk("^Izinkan kamera$")
    tunggu(lambda: izin_kamera(UMPAN), 10, "izin tidak kembali")
    ke_beranda()
    ketuk(id="saring-boleh", gulir=3)
    # Baris di "Terakhir memakai kamera" juga membuka rincian yang sama
    ke_beranda()
    ketuk("^Umpan Uji$")
    cari("^Cabut izin kamera$", detik=8)
    sh("input keyevent 4")


def uji_cabut_semua():
    if status.get("uji_shizuku") != "LULUS":
        raise Lewati("Shizuku tidak tersambung")
    ke_beranda()
    ketuk(id="cabut-semua", gulir=3)
    gambar("15-tanya-cabut")
    ketuk("^Cabut$")
    tunggu(lambda: izin_kamera(UMPAN) is False, 15, "izin tidak tercabut")
    s = cari(id="pulihkan", detik=8, gulir=3)
    gambar("16-dicabut")
    sh("input tap %d %d" % s.tengah)
    tunggu(lambda: izin_kamera(UMPAN), 15, "izin tidak pulih")


def uji_tombol_notifikasi():
    if status.get("uji_shizuku") != "LULUS":
        raise Lewati("Shizuku tidak tersambung")
    sh("input keyevent 3")
    time.sleep(2)  # tombol Home ikut menutup panel, jadi jangan dibuka terlalu cepat
    sh("cmd statusbar expand-notifications")
    time.sleep(2)
    gambar("17-notifikasi")
    try:
        t = cari("(?i)^tutup kamera$", detik=4, wajib=False)
        if not t:
            # Notifikasi senyap tampil ringkas; buka dulu lewat panahnya
            j = cari("^(Memantau kamera|JagaQi)$", detik=4, wajib=False)
            panah = [s for s in pohon() if s.id == "expand_button"]
            if j and panah:
                sh("input tap %d %d" % min(panah, key=lambda s: abs(s.tengah[1] - j.tengah[1])).tengah)
                time.sleep(1)
                gambar("17-notifikasi")
                t = cari("(?i)^tutup kamera$", detik=4, wajib=False)
        if not t:
            raise Lewati("tombol notifikasi tidak terlihat di emulator ini")
        sh("input tap %d %d" % t.tengah)
        tunggu(lambda: "Kamera tertutup" in notifikasi(), 10, lambda: f"notifikasi: {notifikasi()!r}")
        gambar("18-notifikasi-tertutup")
        return f"dumpsys: {kamera_tertutup()}"
    finally:
        sh("cmd statusbar collapse")
        saklar(False)


def uji_tampilan():
    """Tangkapan layar gelap, huruf besar, dan lanskap; sekaligus memastikan tidak ada yang jatuh."""
    ke_beranda()
    sh("cmd uimode night yes")
    time.sleep(2)
    ke_beranda()
    gambar("19-gelap")
    ketuk(id="ke-setelan")
    gambar("20-gelap-setelan")
    sh("cmd uimode night no; settings put system font_scale 1.6")
    time.sleep(2)
    ke_beranda()
    gambar("21-huruf-besar")
    sh("settings put system font_scale 1.0; settings put system accelerometer_rotation 0; settings put system user_rotation 1")
    time.sleep(3)
    gambar("22-lanskap")
    sh("settings put system user_rotation 0")
    time.sleep(2)
    ke_beranda()


def uji_perbarui():
    """Setelah JagaQi diperbarui, pemantau hidup lagi sendiri dan izin tetap ada."""
    keluaran = adb("install", "-r", str(APK / "jagaqi.apk"), t=120)
    if "Success" not in keluaran:
        raise Gagal(keluaran)
    tunggu(latar_hidup, 20, "pemantau tidak hidup lagi setelah diperbarui")
    return notifikasi()


def uji_mulai_ulang():
    if os.environ.get("MULAI_ULANG") != "1":
        raise Lewati("hanya di sebagian versi")
    adb("reboot")
    time.sleep(5)
    adb("wait-for-device", t=180)
    tunggu(lambda: sh("getprop sys.boot_completed") == "1", 180, "emulator tidak menyala lagi")
    sh("wm dismiss-keyguard; input keyevent 82")
    tunggu(latar_hidup, 60, "pemantau tidak hidup setelah HP dimulai ulang")
    return uji_nama("setelah-mulai-ulang", r"sedang dipakai \| Umpan Uji")()


def uji_acak():
    ke_beranda()
    adb("logcat", "-b", "crash", "-c")
    keluaran = sh(f"monkey -p {PAKET} --pct-syskeys 0 --pct-anyevent 0 --throttle 40 -s 7 500", t=120)
    if "CRASH" in keluaran or "ANR" in keluaran:
        raise Gagal(keluaran[-1500:])
    saklar(False)


def uji_tanpa_crash():
    c = adb("logcat", "-d", "-b", "crash")
    if PAKET in c:
        raise Gagal(c[-3000:])
    # Mulai dari nol; ketukan acak bisa meninggalkan halaman pengaturan di atas JagaQi
    sh(f"am start -S -W --activity-clear-task -n {PAKET}/.MainActivity")
    cari("^JagaQi", detik=20)
    if cari("sempat berhenti", detik=1, wajib=False):
        gambar("99-crash")
        raise Gagal("layar laporan crash muncul: " + " ".join(s.teks for s in pohon())[:3000])


status = {}
URUTAN = [
    uji_buka, uji_saklar_terbaca, uji_halaman_sistem, uji_pantau, uji_nama_dasar, uji_nama_dugaan, uji_nama_pasti,
    uji_benar_benar_tertutup, uji_profil_lain, uji_beranda_catatan, uji_shizuku, uji_sekali_ketuk,
    uji_profil_sekali_ketuk, uji_cabut_satu, uji_cabut_semua, uji_tombol_notifikasi, uji_tampilan, uji_perbarui,
    uji_mulai_ulang, uji_acak, uji_tanpa_crash,
]


def main():
    global API
    HASIL.mkdir(exist_ok=True)
    API = int(sh("getprop ro.build.version.sdk"))
    print(f"Android {sh('getprop ro.build.version.release')} (API {API}), {sh('getprop ro.product.model')}")
    sh("svc power stayon true; wm dismiss-keyguard; settings put global window_animation_scale 0; "
       "settings put global transition_animation_scale 0; settings put global animator_duration_scale 0; "
       "settings put secure immersive_mode_confirmations confirmed")
    for nama in ("umpan", "jagaqi"):
        k = adb("install", "-r", "-g" if nama == "umpan" else "-t", str(APK / f"{nama}.apk"), t=180)
        if "Success" not in k:
            sys.exit(f"Gagal memasang {nama}: {k}")
    for f in URUTAN:
        mulai = time.time()
        try:
            rincian, s = f(), "LULUS"
        except Lewati as e:
            rincian, s = str(e), "LEWAT"
        except (Gagal, subprocess.TimeoutExpired, IndexError, AttributeError) as e:
            rincian, s = f"{type(e).__name__}: {e}", "GAGAL"
            gambar(f"gagal-{f.__name__}")
            (HASIL / f"gagal-{f.__name__}.logcat.txt").write_text(adb("logcat", "-d", "-t", "1500"))
        status[f.__name__] = s
        ringkasan.append(f"{s:5} {f.__name__[4:]:22} {time.time() - mulai:5.1f}s  {rincian or ''}")
        print(ringkasan[-1], flush=True)
    (HASIL / "ringkasan.txt").write_text("\n".join(ringkasan) + "\n")
    if "GAGAL" in status.values():
        sys.exit(1)


if __name__ == "__main__":
    main()
