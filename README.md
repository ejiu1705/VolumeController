# Kontrol Volume — Android 13

Aplikasi pengatur volume ringan untuk Android 13 (API 33) yang dapat diakses dari **Control Center (Pusat Kontrol)**, **Baris Samping Cerdas (Smart Sidebar ColorOS / Realme UI)**, dan **Bola Lintasan / Bola Mengambang**.

## Cara Kompilasi APK Langsung dari HP (GitHub Actions)
1. Buka [GitHub](https://github.com) di browser HP dan buat repositori baru (bisa diatur **Private**).
2. Ekstrak arsip ZIP ini, lalu unggah seluruh isi folder `VolumeQuickControl` ke repositori GitHub Anda (pastikan folder `.github/workflows/build.yml` berada di root repositori).
3. Buka tab **Actions** pada repositori Anda — workflow **Build Android APK** akan berjalan otomatis (atau tekan **Run workflow** secara manual).
4. Setelah selesai (centang hijau, ~2–4 menit), buka hasil run tersebut lalu unduh **`KontrolVolume-Android13-APK`** di bagian **Artifacts**, ekstrak, dan pasang file `app-debug.apk`.

## Cara Build APK di Android Studio (PC)
1. Ekstrak file ZIP ini dan buka folder `VolumeQuickControl` di Android Studio (JDK 17).
2. Tunggu Gradle sinkronisasi, lalu pilih **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## Cara Mengaktifkan di HP Android 13 (ColorOS / Realme UI)
- **Control Center**: Tarik panel notifikasi ke bawah > ketuk ikon edit > seret ubin **Volume** ke daftar aktif.
- **Baris Samping Cerdas**: Buka **Baris Samping Cerdas** dari tepi layar > ketuk **Edit** > tambahkan aplikasi **Kontrol Volume**.
- **Bola Mengambang**: Buka aplikasi **Kontrol Volume** > aktifkan sakelar **Aktifkan Bola Mengambang** > berikan izin *Tampilkan di atas aplikasi lain* (dan izin notifikasi).
