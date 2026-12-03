# Suga Panel (Android)

Aplikasi native Kotlin + Jetpack Compose untuk mengontrol bot WhatsApp (index.js).

## Cara pakai
1. Pasang index.js yang sudah ada lapisan API-nya di server, isi `.env`:
   API_ENABLED=true, API_TOKEN=<acak minimal 16 karakter>, API_PORT=3000, API_HOST=0.0.0.0
   lalu restart bot dan pastikan log menampilkan `[API] AKTIF`.
2. Buka folder ini di Android Studio (Koala atau lebih baru, JDK 17), tunggu Gradle sync.
3. Run di HP atau emulator. Isi URL server (mis. http://IP-SERVER:3000) dan token.

## Catatan
- AndroidManifest memakai usesCleartextTraffic="true" supaya bisa http:// saat testing.
  Setelah server memakai HTTPS, ubah menjadi false.
- Port server (3000) harus terbuka di firewall VPS.
- QR login hanya muncul saat bot belum terhubung. Scan dari WhatsApp di HP lain.

## Build APK gratis menggunakan GitHub Actions

1. Upload/push seluruh folder project ini ke repository GitHub.
2. Buka tab **Actions** pada repository.
3. Pilih workflow **Build SugaPanel APK**.
4. Klik **Run workflow**.
5. Setelah workflow selesai dengan status sukses, buka hasil run dan unduh artifact **SugaPanel-debug-apk**.
6. Ekstrak ZIP artifact untuk mendapatkan `app-debug.apk`.

Workflow menggunakan JDK 17, Gradle 8.7, Android SDK 34, dan menjalankan `assembleDebug`.
APK debug cocok untuk testing dan instalasi internal, bukan rilis Play Store.
