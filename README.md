# SeaCart

Aplikasi Android pemesanan seafood dari pemasok lokal. Pembeli memesan per toko, penjual menyiapkan dan mengantar paket, lalu super admin mengawasi transaksi. COD dibayar ke penjual saat barang datang. Transfer, pengembalian, dan pencairan menggunakan **simulasi**, tanpa perpindahan uang sungguhan.

**Miranti · 20240140278 · Pengembangan Aplikasi Mobile 2026**  
Repositori [Miranti20/0278_SeaCart](https://github.com/Miranti20/0278_SeaCart) · Acuan SRS SeaCart v0.3

## Menjalankan demo

Siapkan Node.js 22 atau 24, MySQL Community Server 8.4 dengan InnoDB, Android Studio yang mendukung AGP 9.4.1, JDK 21, Android SDK Platform 37.2 dan Build Tools 37. Gunakan server **MySQL 8.4** untuk sintaks penguncian `FOR UPDATE OF`. Skema akun demo hanya untuk basis data pengembangan.

### 1. Jalankan API

Dari PowerShell di folder tempat menyimpan proyek, jalankan perintah berikut.

```powershell
git clone https://github.com/Miranti20/0278_SeaCart.git
cd 0278_SeaCart/backend
npm ci
Copy-Item .env.example .env
node -e "console.log(require('node:crypto').randomBytes(48).toString('hex'))"
```

Masukkan hasil perintah terakhir ke `JWT_SECRET` di `backend/.env`. Isi `DB_HOST`, `DB_PORT`, `DB_USER`, dan `DB_PASSWORD` sesuai MySQL lokal. Pengguna MySQL memerlukan izin membuat skema `seacart` atau akses ke skema kosong yang sudah disiapkan. Gunakan `DEMO_SEED=true` untuk akun dan produk contoh. Simpan berkas, kemudian jalankan dari `backend/`.

```powershell
npm run db:init
npm start
```

Buka [pemeriksaan API](http://localhost:3000/api/health). Respons normal memuat pesan **SeaCart siap.** Biarkan terminal aktif. `db:init` membaca `schema.sql` dan mengisi `seed.sql` hanya saat tabel pengguna masih kosong. Untuk mengulang seluruh demo dari awal, gunakan nama basis data baru di `DB_NAME` lalu jalankan inisialisasi lagi.

### 2. Jalankan Android

1. Pilih **File → Open** di Android Studio dan buka folder **android** yang berisi `settings.gradle.kts`. Pilih Gradle JDK 21, gunakan wrapper proyek dan tunggu sinkronisasi selesai.
2. Untuk emulator Android Studio, gunakan alamat bawaan `http://10.0.2.2:3000/api/`. Buka alamat `http://10.0.2.2:3000/api/health` di Chrome emulator untuk mengecek koneksi. Gunakan API 26 atau lebih baru.
3. Untuk HP fisik, hubungkan komputer dan HP ke Wi-Fi yang sama. Temukan IPv4 komputer lewat `ipconfig`, lalu isi `SEACART_API_URL=http://192.168.1.20:3000/api/` di `%USERPROFILE%/.gradle/gradle.properties` dengan IP komputer sendiri. Izinkan port 3000 pada jaringan privat dan sinkronkan ulang. HTTP lokal hanya diaktifkan pada varian debug. Untuk rilis gunakan URL HTTPS.
4. Pilih varian **debug**, pilih perangkat, lalu klik **Run**. Untuk demo tiga peran, gunakan beberapa emulator atau keluar dari menu Akun, Toko, atau Administrasi dan masuk dengan peran berikutnya. Tekan ikon muat ulang saat pengguna lain mengubah transaksi.
5. Untuk membuat APK lewat PowerShell, masuk ke folder `android` lalu jalankan `.\gradlew.bat :app:assembleDebug`. Hasilnya ada di `app/build/outputs/apk/debug/app-debug.apk`. Pada macOS/Linux, gunakan `bash gradlew :app:assembleDebug`.

### 3. Akun dan data uji

Semua akun demo di bawah memakai kata sandi **SeaCart!2026**.

| Peran | Email | Data awal |
| --- | --- | --- |
| Pembeli | ayu@seacart.test | Rumah di Kasihan sebagai alamat utama dan Kantor di Gamping |
| Pembeli | bima@seacart.test | Alamat Kasihan untuk uji stok serentak |
| Penjual | penjual@seacart.test | Bahari Segar, aktif, 25 produk |
| Calon penjual | mitra@seacart.test | Pesisir Mina, menunggu verifikasi |
| Super admin | admin@seacart.test | Kelola toko, transaksi, kategori, zona dan audit |

Untuk demonstrasi transfer, gunakan Ayu, alamat Rumah, dan satu paket **Kakap Merah** seharga Rp45.000. Gunakan `DEMO_ROUTE=1999` sebelum memulai server untuk memperoleh ongkir Rp0 secara konsisten. Sesudah penjual menerima pesanan, unggah foto atau PDF contoh dan gunakan referensi **SC-450**. Tujuan simulasi adalah **Bank SeaCart 8800278**. Super admin harus mencocokkan tujuan, nominal total, dan referensi.

| Referensi | Nominal mutasi uji |
| --- | ---: |
| SC-450 | Rp45.000 |
| SC-500 | Rp50.000 |
| SC-550 | Rp55.000 |
| SC-950 | Rp95.000 |
| SC-1000 | Rp100.000 |

Setiap mutasi hanya dapat dipakai sekali. Untuk menguji nominal lain, tambahkan mutasi uji yang sesuai ke `test_bank_mutations` pada database demo. Pembayaran yang sedang diperiksa tetap bisa diverifikasi setelah batas unggah berakhir. Penolakan setelah batas tersebut membatalkan pesanan.

## Aturan pengiriman dan transaksi

- Isi kota/kabupaten dan kecamatan yang berpasangan, misalnya **Bantul / Kasihan** atau **Sleman / Gamping**. Titik peta menyimpan lintang dan bujur. Gamping hanya menerima transfer, Kasihan dan Wirobrajan mendukung COD, Sewon mula-mula nonaktif.
- Kosongkan `DEMO_ROUTE` untuk meminta rute jalan OSRM. Backend menghitung `floor(jarak_meter / 2000) × Rp5.000` saat meninjau dan saat memesan. Jika layanan kehabisan waktu, `ROUTE_FALLBACK=true` mengaktifkan estimasi Haversine × 1,3 yang diberi label di layar. Gunakan `false` untuk mewajibkan rute jalan. Koordinat yang salah atau hasil tanpa rute menghentikan checkout.
- Isi `DEMO_ROUTE` dengan jarak dalam meter atau `fail` untuk simulasi lokal. Mulai ulang API setiap mengganti konfigurasi. Mode jarak tetap diabaikan pada `NODE_ENV=production`.
- Satu checkout menangani seluruh keranjang satu toko. Backend mengunci stok, memvalidasi ulang ringkasan, menyimpan salinan alamat, zona, item dan harga, lalu membersihkan kelompok toko yang dibeli. Kunci idempotensi melindungi pengiriman ulang permintaan yang sama.
- Penjual memiliki waktu dua jam untuk menerima pesanan. Pembeli transfer memiliki waktu dua jam sejak penerimaan untuk mengunggah bukti. Pemeriksaan tenggat berlangsung setiap menit dan saat daftar/detail dibaca.
- Aduan terbuka menahan proses kirim, penyelesaian dan pencairan. Pembatalan sebelum barang berangkat mengembalikan stok satu kali. Stok yang sudah berangkat diperiksa penjual sebelum disesuaikan. Pembatalan pesanan lunas menghasilkan pengembalian penuh. Pada COD, admin mencatat konfirmasi pengembalian tunai dari penjual.
- Sesudah 48 jam sejak pengantaran, admin dapat menutup pesanan lunas dengan bukti yang telah diperiksa, disertai alasan dan tanpa aduan terbuka. Pencairan simulasi hanya sekali untuk transfer selesai, sebesar total termasuk ongkir.

## Status fitur dan struktur

| Bagian | Implementasi |
| --- | --- |
| Autentikasi | Daftar pembeli dan penjual, bcrypt, JWT 15 menit, refresh token 30 hari, keluar dan pencabutan sesi |
| Lima CRUDS | Produk penjual, kategori dan zona admin, alamat dan keranjang pembeli. Masing-masing menyediakan tambah, baca, ubah, hapus, cari |
| Transaksi | COD, transfer, stok, status terpisah, unggahan privat, aduan, pengembalian, pencairan, audit |
| Efisiensi | Pesan Lagi, Perlu Tindakan, Alamat Utama, Stok Menipis, paginasi 20 item |
| Penyimpanan | Data bisnis di MySQL. Sesi privat dan nota per akun di Android. Bukti transaksi diakses lewat API terautentikasi |
| Antarmuka | Kotlin, Compose Material 3, tema terang/gelap, Navigation Compose bertipe, label status, Rupiah dan WIB |

- `android/app/src/main/java/com/example/seacart/ui` memuat layar per peran, tema, komponen formulir dan navigasi.
- `viewmodel` mengelola StateFlow, pemuatan data, kesalahan dan efek navigasi. `data` memuat repository, kontrak Retrofit, DTO, OkHttp, sesi dan pembuatan nota PDF.
- `backend/src` memisahkan konfigurasi basis data, autentikasi, validasi, administrasi, katalog, perutean, checkout dan pemrosesan pesanan. Tanggal di basis data menggunakan UTC.
- Nota disimpan di `filesDir/receipts/{userId}/nota_{orderNumber}.pdf`. Akses **Akun → Nota offline** dari akun pembeli yang masih aktif. Unggahan bukti menerima JPG, PNG atau PDF hingga 5 MB. Foto produk menerima JPG dan PNG.
- Peta memakai [OpenStreetMap](https://www.openstreetmap.org/copyright) dan rute memakai [OSRM](https://project-osrm.org/). Foto ilustrasi per kelompok produk demo berasal dari [TheMealDB](https://www.themealdb.com/) dan [CSIRO, ScienceImage 10696](https://commons.wikimedia.org/wiki/File:CSIRO_ScienceImage_10696_Mud_crabs_are_caught_measured_tagged_and_released_as_part_of_the_research_into_the_effectiveness_of_green_zones_in_Moreton_Bay.jpg). Foto produk penjual berasal dari unggahan toko.

## Hasil verifikasi 29 Desember 2026

| Pemeriksaan | Hasil |
| --- | --- |
| Build debug dan paket tes perangkat | Berhasil. APK memakai minSdk 26, targetSdk 35, compileSdk 37.2 |
| Aturan backend | 3 tes lulus untuk tarif, rute gagal dan identifikasi berkas |
| Integrasi Express + MySQL 8.4 | 15 tes lulus. Termasuk pemesanan stok terakhir secara bersamaan, keranjang lintas toko, idempotensi, verifikasi, refund dan pencairan |
| Android JVM dan Robolectric API 35 | 7 tes lulus termasuk navigasi tiga peran yang terhubung ke API lokal dan MySQL, serta pembatasan akses nota tersimpan |
| Pemeriksaan di perangkat | Pembuatan PDF native dan pemeriksaan visual nota masih perlu dijalankan di HP atau emulator. Uji jarak otomatis menggunakan nilai simulasi untuk memastikan batas tarif |

## Pengujian aplikasi Android

- **Build dan pengujian lokal**. Jalankan `bash gradlew :app:assembleDebug :app:testDebugUnitTest` dari `android/` atau gunakan `.\gradlew.bat` di PowerShell. Tes lokal memeriksa deklarasi Retrofit, format WIB dan Rupiah, batas stok, identitas tujuan navigasi, alur pendaftaran serta pembatasan akses nota yang sudah tersimpan.
- **Uji tiga peran dengan API**. Jalankan backend berisi seed awal di komputer yang sama. Gunakan skema demo baru agar alamat dan toko bawaan tersedia. Di PowerShell, jalankan perintah berikut dari `android/`. Parameter alamat di sini hanya berlaku pada Gradle untuk pengujian JVM. Uji ini otomatis dilewati ketika alamat pengujian lokal tidak dipilih.

  ```powershell
  .\gradlew.bat :app:testDebugUnitTest "-PSEACART_API_URL=http://127.0.0.1:3000/api/"
  ```

  `LiveTest` masuk sebagai pembeli dan membuka keranjang, alamat, serta nota. Pengujian dilanjutkan ke halaman produk dan pesanan penjual, lalu dasbor dan daftar penjual dari akun admin.
- **PDF native**. Sambungkan emulator atau perangkat, lalu jalankan `.\gradlew.bat :app:connectedDebugAndroidTest` dari folder Android. `ReceiptDeviceTest` membuat file lewat `PdfDocument`, membaca tanda pengenal PDF melalui `FileProvider`, dan memeriksa pembatasan akses antar akun. Lanjutkan UJI-01 untuk pemeriksaan visual nota. Pengujian di perangkat perlu dijalankan terpisah dari pengujian JVM.

## Checklist penerimaan SRS

Jalankan `npm test` dan `npm run test:integration` dari `backend`. Pengujian integrasi membuat skema sementara dengan nama acak lalu menghapus skema itu setelah tes. Gunakan akun MySQL lokal yang boleh membuat dan menghapus skema pengujian. Pada folder `android` jalankan `.\gradlew.bat :app:testDebugUnitTest`. Siapkan koneksi internet untuk unduhan dependensi pertama.

| Uji | Langkah dan hasil yang diharapkan |
| --- | --- |
| UJI-01 | Ayu memasukkan Kakap Merah ke keranjang dan checkout COD di Kasihan. Penjual menerima, memeriksa kemasan, menandai dikirim, mengunggah bukti dan mencatat uang sesuai total. Ayu mengonfirmasi, mengunduh nota, lalu membuka ulang dari Akun saat jaringan mati. |
| UJI-02 | Checkout transfer mengikuti contoh SC-450. Kirim bukti pertama dengan referensi keliru. Admin menolak beserta alasan. Unggah ulang sebelum tenggat dengan SC-450. Admin menyetujui, penjual mengantar, pembeli menyelesaikan dan admin mencatat satu pencairan. Periksa riwayat penjual. |
| UJI-03 | Masukkan satu Udang Windu terakhir ke keranjang Ayu dan Bima. Jalankan tes integrasi serentak. Harapkan satu 201 dan satu 409. Batalkan sebelum kirim dua kali dan cek stok kembali sekali. Ajukan aduan pada pesanan lunas dan pastikan penyelesaian tertahan hingga keputusan admin. |
| UJI-04 | Tambah, cari, buka, ubah dan hapus kategori, zona, alamat, produk, serta item keranjang. Hapus rujukan keranjang sebelum produk, lalu kategori. Periksa penolakan akses akun lain dan penghapusan produk yang pernah dipesan. |
| UJI-05 | Ubah `DEMO_ROUTE` berturut-turut menjadi 1999, 2000, 3999 dan 4000, mulai ulang API dan muat ulang checkout. Harapkan Rp0, Rp5.000, Rp5.000, Rp10.000. Ganti ke Gamping dan cek COD hilang. Gunakan `fail` untuk memeriksa tombol pesan terkunci. |
| UJI-06 | Selesaikan pesanan berisi dua produk. Ubah harga satu produk dan habiskan stok produk lainnya. Tekan Pesan Lagi. Periksa harga baru dan alasan item kedua dilewati. |
| UJI-07 | Periksa Perlu Tindakan pada tiap akun selama transaksi. Tinjau pesanan berpindah ke unggah bukti, verifikasi, pengiriman, serah terima, lalu konfirmasi penerimaan sesuai peran. Untuk COD lewati verifikasi transfer. |
| UJI-08 | Jadikan Rumah sebagai alamat utama, buka checkout, pilih Kantor dan periksa estimasi baru. Hapus alamat utama, buka ulang checkout dan pastikan pemilihan alamat diminta. |
| UJI-09 | Pada Produk, ubah stok melalui tombol cepat menjadi 4, 3, 1, lalu 0. Cek Stok Menipis hanya pada 3 dan 1, Stok Habis pada 0, serta tombol tambah ke keranjang menjadi nonaktif. |

## Progres mingguan

| Tanggal | Progres tercatat |
| --- | --- |
| 22 November 2026 | Inisialisasi proyek Android Studio pada 9de1332. |
| 29 Desember 2026 | Implementasi bertahap REST API, MySQL, tampilan tiga peran, transaksi, nota, pengujian dan panduan demo. |

Riwayat commit mencatat tanggal pengerjaan aktual. Untuk pembaruan berikutnya, tambahkan baris bertanggal berisi fitur, hasil uji, dan kendala minggu tersebut.

<details>
<summary>Contoh struktur pesan commit berdasarkan tahapan yang sudah dikerjakan</summary>

- [039aee6](https://github.com/Miranti20/0278_SeaCart/commit/039aee65a5c1874f60074d2159efe34c247451c1) Tata proyek Android dan dokumentasikan progres awal SeaCart
- [b710f74](https://github.com/Miranti20/0278_SeaCart/commit/b710f74252468e7a943ede32fb96246ef7472982) Siapkan dependensi API, konfigurasi lokal dan versi paket terkunci
- [085b5a0](https://github.com/Miranti20/0278_SeaCart/commit/085b5a08c803c9cfb7cc8be1c5398da8b7494173) Definisikan relasi katalog, akun, pengiriman, transaksi dan audit InnoDB
- [495d2ea](https://github.com/Miranti20/0278_SeaCart/commit/495d2ea40b4addbb73373badfd97bd52d281873e) Tambahkan inisialisasi aman dan data demo untuk tiga peran serta 25 produk
- [375889b](https://github.com/Miranti20/0278_SeaCart/commit/375889b42d062b6cf25047634198f74b43575c14) Validasi formulir, koordinat dan jenis unggahan berdasarkan isi berkas
- [264f817](https://github.com/Miranti20/0278_SeaCart/commit/264f81764dbe5b042b788637a8a7910c7317c9b7) Lindungi sesi dengan bcrypt, JWT, refresh token dan pemeriksaan hak akses
- [4258bdd](https://github.com/Miranti20/0278_SeaCart/commit/4258bddc33f0d5ee6e55ae7c5c33a65cc4174349) Kelola toko, zona, kategori, alamat utama, mutasi dan audit
- [7eb47ac](https://github.com/Miranti20/0278_SeaCart/commit/7eb47acd9931063443025714007a5afec80c8edb) Tambahkan CRUDS produk dan keranjang dengan kontrol stok dan kepemilikan
- [f29ed36](https://github.com/Miranti20/0278_SeaCart/commit/f29ed36e3c69e80b87878b9483ee69fb9daf8808) Konfigurasi Compose BOM 2026.12, navigasi bertipe dan Retrofit untuk API 26+
- [4b7ee64](https://github.com/Miranti20/0278_SeaCart/commit/4b7ee646a7e862f959d1409a7034e6f7b3a6e707) Hitung tarif per 2 km dari rute jalan dan sediakan simulasi uji
- [ef57851](https://github.com/Miranti20/0278_SeaCart/commit/ef578515fc795dc644be8d64190d79418a28412a) Reservasi stok atomik, validasi penawaran, idempotensi dan Pesan Lagi
- [f583be0](https://github.com/Miranti20/0278_SeaCart/commit/f583be06a716367903d129d9b6737fddfa687b06) Jaga transisi pesanan, tenggat, bukti privat, pengaduan dan penyelesaian dana
- [78b0d4d](https://github.com/Miranti20/0278_SeaCart/commit/78b0d4de04f2a1902bab4f8966a03189187fecb2) Hubungkan modul Express, pemeriksaan kesehatan dan pembatalan berkala
- [b26ce85](https://github.com/Miranti20/0278_SeaCart/commit/b26ce855b111766a1c9a8444304858c833cb2711) Uji tarif, MIME, konkurensi dan siklus transaksi pada MySQL terisolasi
- [37260a2](https://github.com/Miranti20/0278_SeaCart/commit/37260a285cd47df4c4c3fda3cd0f9bdbdab55e50) Sesuaikan SDK 37.2 dengan metadata Compose dan batasi HTTP pada debug
- [9625f3d](https://github.com/Miranti20/0278_SeaCart/commit/9625f3d8bbfb08839fa89252ae8ef7f8d75ac475) Tambahkan ikon SeaCart, format Rupiah, waktu WIB dan indikator stok
- [ec33c31](https://github.com/Miranti20/0278_SeaCart/commit/ec33c313ef581f2075c06bff41ddc78d7c2587be) Definisikan DTO dan kontrak Retrofit untuk setiap peran
- [8e8d03b](https://github.com/Miranti20/0278_SeaCart/commit/8e8d03b66035a709cd01c1b2b2c7e2497d2ab762) Kelola sesi privat, autentikasi ulang dan pesan kesalahan API
- [4de92b3](https://github.com/Miranti20/0278_SeaCart/commit/4de92b3ef10436a83b07b3bbcf213ba633937d7f) Simpan dan buka nota PDF bertingkat halaman di ruang privat pembeli
- [c040537](https://github.com/Miranti20/0278_SeaCart/commit/c0405375642b73a1de808e782d33137d2834a9c7) Pisahkan operasi akun, katalog dan unggahan dari antarmuka
- [06d2e9b](https://github.com/Miranti20/0278_SeaCart/commit/06d2e9b829a9a10a75d4cda8b9f3e0b2b1b9c5fe) Tambahkan state layar, navigasi bertipe dan penanganan aksi asinkron
- [9a603a4](https://github.com/Miranti20/0278_SeaCart/commit/9a603a4bc5d9f4a317c9c5f922e0ee5fefdd2298) Terapkan palet maritim terang dan gelap beserta komponen formulir
- [8a74c5d](https://github.com/Miranti20/0278_SeaCart/commit/8a74c5d1fb5cbde305084962c979e5a71327102f) Tutup dokumen PDF dengan benar setelah penulisan atomik
- [3617fdf](https://github.com/Miranti20/0278_SeaCart/commit/3617fdfc22987738f1c8f2ecdadae9c1cdc3eee5) Sediakan peta titik antar dengan preset lokasi uji dan isian koordinat
- [39bdb3f](https://github.com/Miranti20/0278_SeaCart/commit/39bdb3f982289bfc28af386b78dab69a744aad39) Buat layar masuk serta pendaftaran pembeli dan calon penjual
- [2324237](https://github.com/Miranti20/0278_SeaCart/commit/23242379edf92559fabacfb78de6be3bdc2a89ee) Bangun pengelolaan alamat utama dan konfirmasi ongkir per toko
- [05a64a9](https://github.com/Miranti20/0278_SeaCart/commit/05a64a9d99a8ef40dd42396c5c2c23252324cb4d) Lengkapi editor produk, stok cepat, titik toko dan riwayat pencairan
- [b722cdb](https://github.com/Miranti20/0278_SeaCart/commit/b722cdbf0c0d3fda4c3209fdd1d76a4d6bc58f21) Tampilkan katalog filter, detail produk dan keranjang per pemasok
- [8ad0b01](https://github.com/Miranti20/0278_SeaCart/commit/8ad0b013d2a2aec95a49539e897b20efcb57d5fa) Tambahkan persetujuan penjual, CRUDS kategori, zona dan riwayat audit
- [a695937](https://github.com/Miranti20/0278_SeaCart/commit/a695937ea2aacde280675829b4efe64559ad7f19) Hubungkan filter Perlu Tindakan, daftar transaksi dan dasbor
- [e8bfbc5](https://github.com/Miranti20/0278_SeaCart/commit/e8bfbc5247d024c557a39b2f3c636d110d0c4045) Lengkapi alur COD, bukti transfer, sengketa dan pencairan dari detail pesanan
- [47a3c85](https://github.com/Miranti20/0278_SeaCart/commit/47a3c85f07487ac2028833b0e82d35a6fb191ea3) Pratinjau bukti gambar dan PDF terautentikasi di dalam aplikasi
- [3fc050d](https://github.com/Miranti20/0278_SeaCart/commit/3fc050dceb08ed322b1f5d99112175db0c070df4) Rangkai navigasi Compose untuk pembeli, penjual, dan super admin
- [b42a833](https://github.com/Miranti20/0278_SeaCart/commit/b42a833667aa6f7aba331e8c3450e5249a794d20) Perluas pengujian MySQL hingga UJI-09 dan penangguhan toko

</details>
