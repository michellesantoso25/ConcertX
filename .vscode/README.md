# Menjalankan ConcertX dari VS Code

1. Buka folder repo `ConcertX` sebagai workspace di VS Code.
2. Pasang rekomendasi ekstensi ketika VS Code menawarkannya.
3. SDK berada di `~/Library/Android/sdk` dan AVD yang disiapkan bernama `Pixel_API_37`.
4. Pilih **Terminal > Run Task > Android: Start emulator**, lalu masukkan `Pixel_API_37`.
5. Pilih **Terminal > Run Task > Android: Install and run on device**. Task ini membangun APK, memasangnya, lalu membuka ConcertX. Bisa juga tekan `Cmd+Shift+B` untuk build saja.

Java 21 diperlukan oleh konfigurasi Gradle proyek ini. Gradle Wrapper akan mengunduh distribusi Gradle dan toolchain yang diperlukan saat build pertama kali.
