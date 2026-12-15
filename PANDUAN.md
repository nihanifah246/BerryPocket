# BerryPocket - Panduan

## 1. Build (tanpa Firebase pun bisa jalan)
1. Install **Android Studio** versi terbaru (Koala / Ladybug / Meerkat atau lebih baru). Pakai JDK bawaan Studio (17+).
2. File > Open > pilih folder `BerryPocket2`. Tunggu *Gradle sync* selesai (butuh internet, pertama kali beberapa menit).
   - Jika Studio menawarkan "Update Gradle/AGP", boleh pilih **Don't remind / Ignore**; proyek ini sudah konsisten.
3. Colok HP/tablet (USB debugging aktif) atau pakai emulator, lalu tekan **Run ▶**.
4. TIDAK perlu `google-services.json`. Aplikasi langsung jalan dalam **mode lokal**.

## 2. Mengaktifkan sinkronisasi hp <-> tablet (sekali saja)
1. https://console.firebase.google.com > **Add project** (Spark/gratis cukup).
2. Project Overview > ikon Android > package name: `com.example.berrypocket` > Register app.
   Download `google-services.json` HANYA untuk dibaca (jangan dimasukkan ke proyek). Buka file itu dan salin:
   - `project_info.project_id`            -> **Project ID**
   - `client[0].client_info.mobilesdk_app_id` -> **App ID** (bentuk `1:1234:android:abcd`)
   - `client[0].api_key[0].current_key`   -> **API key**
3. Build > **Authentication** > Get started > Sign-in method > aktifkan **Email/Password**.
4. Build > **Firestore Database** > Create database (production mode) > tab **Rules**, tempel lalu Publish:
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{db}/documents {
       match /users/{uid}/{document=**} {
         allow read, write: if request.auth != null && request.auth.uid == uid;
       }
     }
   }
   ```
5. Di aplikasi (di **hp dan tablet**): Pengaturan > isi 3 kolom Firebase > *Simpan konfigurasi* > (tutup & buka ulang app jika status belum berubah) > **Daftar** (pertama kali) atau **Masuk** dengan email+password yang SAMA di kedua device.
6. Status "Tersinkron" = sukses. Catatan di hp muncul di tablet dan sebaliknya; offline pun jalan, lalu sinkron saat online.

## 3. Google Calendar
Pengaturan > **Hubungkan kalender** > izinkan. Pastikan akun Google sudah login di HP (Setelan HP > Akun) dan sinkron kalender aktif.
- Centang kalender yang ingin ditampilkan di tab Kalender.
- Pilih satu kalender dengan tombol radio **Ekspor** -> jadwal baru/yang diedit otomatis masuk ke Google Calendar.
- Ekspor terjadi dari device tempat jadwal disimpan (tidak ganda di device lain).

## 4. Widget
Tekan lama layar utama > Widget > **BerryPocket**: Agenda Hari Ini, Kalender Bulan, Habit (tap untuk centang), D-day Anniversary.

## 5. Catatan penting / batasan
- Foto diary dikecilkan dan disimpan di dalam data (maks 4 foto/diary) agar tidak perlu Firebase Storage (yang kini berbayar). Tulisan tangan + foto yang sangat banyak bisa melewati batas 1 MB per dokumen Firestore; kurangi foto bila gagal sinkron.
- Notifikasi: izinkan saat diminta (Android 13+). Alarm tidak persis-ke-detik (hemat baterai). Jika HP agresif mematikan app (Xiaomi/Oppo/dll), matikan "battery optimization" untuk app ini.
- Perkiraan period/masa subur hanya estimasi, bukan alat medis.
- PIN hanya mengunci tampilan app (tersimpan di device), bukan enkripsi data.
- Belum ada: login Google, backup selain Firebase, stiker gambar (saat ini emoji), iOS.
- Jika ingin mengganti nama paket (`com.example.berrypocket`), ganti di `app/build.gradle.kts`, folder Kotlin, dan semua baris `package`; lalu daftarkan ulang app di Firebase.

## 6. Jika Gradle sync/build gagal
Kirimkan teks error PERTAMA dari tab **Build** (bukan semua baris) dan versi Android Studio-mu; biasanya tinggal satu baris yang perlu diperbaiki. Penyebab umum: tidak ada internet saat sync, JDK < 17 (Settings > Build Tools > Gradle > Gradle JDK pilih "jbr-17" atau lebih), atau SDK 35 belum terpasang (SDK Manager > Android 15 / API 35).
