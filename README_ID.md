# ADZAN Bridge v1.0.0 — Android companion untuk Xiaomi Watch S5
Project Android native Java. Package: id.adzan.bridge.
Tujuan: jadwal salat dan notifikasi Android mandiri yang dapat dipilih sebagai satu aplikasi pada Mi Fitness, tanpa mengakses atau mengubah notifikasi bank BSI/BYOND.

## STATUS WAJIB DIBACA
SOURCE PROJECT + BUILD WORKFLOW. Android SDK, Android Build Tools dan Gradle tidak tersedia di lingkungan pembuat; build APK debug dilakukan lewat GitHub Actions (artifact ADZAN-Bridge-debug) dan belum diuji pada perangkat Android/POCO. Jangan mengganti ekstensi ZIP menjadi APK.
Java calculation engine berhasil dikompilasi dan diuji 7.833 pemeriksaan parity dengan ADZAN watch v0.3.0. Static permission check lulus. Ini tidak menjamin perangkat lulus.

## Fitur
- Jadwal salat 5 waktu offline, default Purbalingga; 9 kota Indonesia (WIB/WITA/WIT), koreksi ±15 menit. Sama dengan algoritma ADZAN watch v0.3.0. Opsi Kriteria Muhammadiyah memakai sudut Subuh −18° (default nonaktif, tetap −20°).
- Sinkronisasi online opsional (default OFF) mengambil jadwal Kemenag dari api.myquran.com via HTTPS saat aplikasi dibuka, menyimpan cache hari ini & besok, dan fallback ke hisab offline bila gagal/offline. Saat Kriteria Muhammadiyah aktif, jadwal memakai hisab lokal −18°.
- Pengingat otomatis (default OFF sampai diaktifkan), bisa pilih masing-masing salat. Menjadwalkan satu exact alarm untuk waktu berikutnya tiap salat yang aktif; setelah alarm diterima jadwal disiapkan lagi untuk hari berikutnya. Receiver reschedule setelah reboot, perubahan waktu/timezone, update aplikasi dan persetujuan izin alarm.
- Dedup persisten berdasarkan nama salat/tanggal lokal; alarm yang lebih dari 5 menit terlambat dilewati. Test 15 detik dilewati jika lebih dari 120 detik terlambat. Battery optimization, force-stop, reboot sebelum unlock dan izin OEM dapat mempengaruhi eksekusi; perlu uji nyata.
- Uji notifikasi langsung, uji alarm 15 detik, batalkan uji.
- Channel suara notifikasi standar (default) atau nada rekaman adzan yang sama dengan watch; durasi suara notifikasi di HP bergantung OS/OEM/pengaturan channel. Tidak ada klaim rekaman penuh diputar otomatis dari speaker jam.
- Mode default 100% offline. Tidak memerlukan GPS, aksesibilitas, akses baca notifikasi, akun, atau akses bank. Izin: POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM, RECEIVE_BOOT_COMPLETED, VIBRATE, dan INTERNET (hanya dipakai bila Sinkronisasi online diaktifkan; permintaan HTTPS hanya berisi ID kota dan tanggal, tanpa akun/data pribadi). Tidak ada upload data aplikasi. Mi Fitness sendiri tetap melakukan penerusan OS.
- Tidak ada layanan latar belakang yang dipertahankan secara paksa. Tidak ada silent audio.

## Opsi A — Build APK gratis via GitHub Actions (rekomendasi)
1. Ekstrak ZIP, buka folder ADZAN_Bridge_v1.0.0. Pastikan file settings.gradle dan folder .github/workflows ada di root repo.
2. Buat repository GitHub pribadi baru dengan branch main. Commit semua source (termasuk folder .github yang tersembunyi) dan push ke repo. Jangan unggah file keystore/password.
3. Buka Actions > Build ADZAN Bridge APK > Run workflow. Workflow juga dipicu saat push ke main.
4. Tunggu Compile and lint serta Verify APK signature sukses. Unduh artifact ADZAN-Bridge-debug di akhir run, ekstrak app-debug.apk.
5. Jika workflow gagal, lihat log step yang gagal. Tidak ada APK yang dinyatakan siap sampai build benar-benar PASS. Workflow bukan deployment ke Play Store.
6. CI menggunakan debug signing standar. Jika membangun ulang di runner berbeda, sertifikat debug mungkin berubah; Android dapat menolak update. Catat pengaturan sebelum reinstall; untuk rilis berkelanjutan gunakan signing key tetap dan simpan secara aman.

## Opsi B — Build di Windows/Android Studio
- Pasang Android Studio dengan Android SDK Platform 35 dan Build Tools 36.0.0, JDK 17 serta Gradle 9.9.4 (AGP 9.5.0).
- Buka folder project di Android Studio, pilih Gradle 9.9.4 (pasang lokal atau jalankan gradle wrapper --gradle-version 9.9.4 setelah Gradle tersedia). Gradle wrapper JAR tidak disertakan karena tidak dapat diunduh di lingkungan pembuat.
- Untuk mode terminal, set ANDROID_HOME atau local.properties sdk.dir sesuai SDK Anda, pastikan gradle ada di PATH, lalu jalankan Build_APK_Windows.bat, atau:
  gradle --no-daemon :app:assembleDebug :app:lintDebug
- APK: app/build/outputs/apk/debug/app-debug.apk. Verifikasi dengan SDK apksigner verify --verbose app/build/outputs/apk/debug/app-debug.apk.
- Debug APK untuk uji lokal; bukan APK production. Android mungkin meminta izin instalasi dari sumber lokal; hanya instal paket hasil build sendiri, tidak perlu menonaktifkan Play Protect.

## Instalasi dan konfigurasi POCO + S5
1. Instal APK hasil build pada POCO X8 Pro Max. Buka ADZAN Bridge, pilih kota sesuai lokasi. Bandingkan jadwal dengan jadwal resmi Kemenag; koreksi jika perlu. Jangan menggunakan jadwal perkiraan tanpa pemeriksaan.
2. Tekan Izinkan notifikasi dan Izinkan alarm tepat waktu. Android 13+ memerlukan izin notifikasi; Android 12+ dapat memerlukan akses khusus alarm tepat. Jika izin ditolak, pengingat otomatis tidak dijadwalkan (tanpa fallback yang diam-diam terlambat).
3. Aktifkan pengingat otomatis dan pilih salat. Periksa status jumlah alarm terdaftar. Tombol Jadwalkan ulang dapat dipakai setelah perubahan izin.
4. Mi Fitness > Perangkat > Notifikasi dan panggilan > Notifikasi aplikasi > Notifikasi khusus. Pilih ADZAN Bridge. Nonaktifkan penerusan BSI/BYOND di Mi Fitness saja jika tidak menginginkan notifikasi bank di jam. **Pertahankan notifikasi BSI di pengaturan Android**.
5. Pada Android/HyperOS, pastikan Mi Fitness dan ADZAN Bridge diizinkan berjalan sesuai pengaturan latar belakang/auto-start dan notifikasi. Jangan mematikan semua keamanan sistem. Matikan DND saat uji jika perlu.
6. Tekan Kirim notifikasi sekarang. Periksa panel notifikasi POCO dan Watch S5.
7. Tekan Uji alarm dalam 15 detik, matikan layar, tunggu. Jika tidak tepat 15 detik, periksa izin alarm/baterai. Uji berulang cepat saat Doze bisa ditunda; jangan menganggap jam menerima notifikasi hanya karena toast muncul.
8. Uji waktu salat berikutnya, lalu reboot HP (setelah unlock) dan uji jadwal esok. Status aplikasi hanya mengindikasikan permintaan terdaftar/dikirim, bukan bukti suara/notifikasi sampai di jam.
9. Saat pengingat tidak dibutuhkan, matikan master switch. Test 15 detik independen dari master, dapat dibatalkan dengan tombol uji.

## Batasan praktis
- ADZAN Bridge hanya mengirim notifikasi ke Android; sinkronisasi menuju jam bergantung pada Mi Fitness/Bluetooth dan konfigurasi notifikasi.
- BSI terus menerima notifikasi pada HP. Tidak diperlukan MacroDroid/Notification Listener.
- Notifikasi diteruskan ke Watch S5, bukan instruksi untuk menjalankan RPK ADZAN atau memutar adzan lengkap pada speaker jam. Tidak perlu memasang RPK baru untuk menggunakan Bridge.
- Jadwal memakai pendekatan astronomi versi Watch sebelumnya, bukan jadwal resmi Kemenag. Lokasi preset, bukan lokasi pengguna real-time. Tidak ada fungsi sinkronisasi otomatis pengaturan jam dan HP. Pilih kota dan koreksi yang sama di keduanya.
- Alarm Android bukan jaminan absolut: izin dicabut, force-stop, pengaturan HyperOS, battery saver, perangkat mati, dan DND dapat menyebabkan pengingat gagal atau terlambat. Selalu sediakan pengingat cadangan selama pengujian.
- Rilis ini belum diuji pada perangkat dan belum siap disebut APK siap instal.

## Pengujian
- tests/watch_parity.csv: 270 kombinasi kota, tanggal dan koreksi; setiap slot diuji kesesuaian dengan watch, urutan, rollover, timezone.
- tests/PrayerParityTest.java dan reference/prayer-watch.js: sumber pengujian parity.
- tests/ParseAdzan.java: parsing syntax Java saja.
- tests/verify_project.py: pemeriksaan statis manifest dan privasi.
- QA_PRAYER.json, QA_SYNTAX.json, QA_STATIC.json, QA_BUILD.json.

## Dokumentasi resmi
- Android exact alarms: https://developer.android.com/develop/background-work/services/alarms
- Android 14 permission alarm: https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
- AGP 8.7: https://developer.android.com/build/releases/agp-8-7-0-release-notes
- Xiaomi Watch S5 FAQ: https://www.mi.com/global/support/faq/details/KA-703529/
