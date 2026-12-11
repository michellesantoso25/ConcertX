# ConcertX

ConcertX adalah aplikasi Android untuk menemukan konser dan mengelola pembelian tiket. Proyek ini dibuat dengan Kotlin, Android SDK, dan SQLite.

## Fitur

- Registrasi akun dan login dengan verifikasi OTP melalui SMS.
- Daftar konser dari layanan JSON (Volley), disimpan sebagai cache lokal SQLite.
- Pencarian berdasarkan judul konser, artis, atau kota.
- Detail konser dengan lokasi venue di Google Maps.
- Pembelian tiket dengan validasi jumlah dan stok.
- Melihat, memperbarui, dan menghapus transaksi (stok konser ikut disesuaikan).
- Profil akun dan logout.

## Persiapan

1. Pasang Android Studio atau Android SDK, JDK 21, dan Android Emulator.
2. Pastikan SDK berada di `~/Library/Android/sdk` atau sesuaikan `sdk.dir` di `local.properties`.
3. Tambahkan Maps API key di `local.properties`:

   ```properties
   MAPS_API_KEY=YOUR_GOOGLE_MAPS_API_KEY
   ```

   Aktifkan **Maps SDK for Android** pada project Google Cloud terkait. Jangan commit atau membagikan `local.properties` maupun API key.
4. Untuk pengiriman SMS sungguhan, jalankan aplikasi di perangkat Android yang mendukung SMS, gunakan nomor yang benar, dan izinkan permission SMS saat diminta. Emulator tidak mengirim SMS ke nomor telepon sungguhan; pada debug build, kode OTP dapat dilihat di Logcat dengan tag `OTP`.

## Build dan jalankan dari terminal

Dari direktori project:

```bash
# Lihat nama emulator yang tersedia
"$HOME/Library/Android/sdk/emulator/emulator" -list-avds

# Jalankan emulator (contoh nama AVD)
"$HOME/Library/Android/sdk/emulator/emulator" -avd Pixel_API_37

# Build dan pasang aplikasi ke perangkat/emulator yang aktif
./gradlew installDebug
```

Periksa koneksi perangkat jika Gradle menampilkan `No connected devices`:

```bash
"$HOME/Library/Android/sdk/platform-tools/adb" devices
```

Untuk membuka aplikasi yang sudah terpasang:

```bash
"$HOME/Library/Android/sdk/platform-tools/adb" shell monkey -p com.example.concertx 1
```

## Dokumentasi proyek

Dokumentasi eksternal dan screenshot aplikasi tersedia di [`documentation/`](documentation/).