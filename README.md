# SeaCart · Aplikasi Android

Aplikasi Android untuk memesan kepiting dan aneka seafood langsung dari pemasok. Pembeli memesan per toko, penjual menyiapkan dan mengantar pesanan, sedangkan super admin memeriksa pembayaran dan menangani aduan. Pembayaran pada proyek kuliah ini memakai data simulasi.

**Miranti · 20240140278 · Pengembangan Aplikasi Mobile 2026**  
[Miranti20/0278_SeaCart](https://github.com/Miranti20/0278_SeaCart) · SRS SeaCart v0.3

## Kode proyek

- [Mobile](android/) memuat aplikasi Kotlin dan Jetpack Compose. Buka folder `android` lewat Android Studio.
- [API SeaCart](https://github.com/Miranti20/0278_SeaCart_API) memuat layanan REST dengan Express dan MySQL 8.0. Repositori Mobile juga menyimpan [salinan backend](backend/) agar paket lama tetap bisa dijalankan. Gunakan satu peluncur saja.
- [Riwayat perubahan API](https://github.com/Miranti20/0278_SeaCart/commits/master/backend/) dan [riwayat Mobile](https://github.com/Miranti20/0278_SeaCart/commits/master/android/) mencatat pengembangan masing-masing bagian.

## Cara menjalankan di Windows

Gunakan Android Studio dengan JDK 21, Android SDK Platform 37.2, Build Tools 37, emulator API 26 ke atas, Node.js 22 atau 24 termasuk npm, serta MySQL **Server** 8.0. Workbench saja belum menyediakan program server. Siapkan internet untuk pengunduhan pertama, peta, foto ilustrasi dan rute jalan.

1. Ekstrak ZIP API dan Mobile ke dua folder terpisah di laptop yang sama. Tutup jendela server SeaCart versi sebelumnya agar port 3000 tersedia.
2. Dari folder API, klik dua kali **Mulai-SeaCart.cmd**. Tunggu tulisan **SeaCart siap. HTTPS aktif di port 3000**. Biarkan jendela terbuka.
3. Di Android Studio, klik **Open** dan pilih folder **android** dari proyek Mobile. Tunggu Gradle selesai, pilih modul **app** dan emulator, lalu klik **Run ▶**. Buka aplikasi **SeaCart 1.2** jika ada versi lama di emulator.

Tidak perlu mengaktifkan XAMPP, membuka Postman, mengimpor SQL, memasang APK manual, atau memasukkan kata sandi MySQL lama. Tekan **Ctrl+C** di jendela server untuk mengakhiri demo. Untuk membuka kembali, ulangi langkah 2 dan tekan Run pada proyek yang sama.

## Akun dan data uji

Semua akun demo di bawah memakai kata sandi **SeaCart!2026**.

| Peran | Email | Data awal |
| --- | --- | --- |
| Pembeli | ayu@seacart.test | Rumah di Kasihan sebagai alamat utama dan Kantor di Gamping |
| Pembeli | bima@seacart.test | Alamat Kasihan untuk uji stok serentak |
| Penjual | penjual@seacart.test | Bahari Segar, aktif, 25 produk |
| Calon penjual | mitra@seacart.test | Pesisir Mina, menunggu verifikasi |
| Super admin | admin@seacart.test | Kelola toko, transaksi, kategori, zona dan audit |

### Uji pesanan pertama

1. Masuk sebagai Ayu. Buka **Akun → Alamat saya** untuk mengubah titik di peta. Ketuk atau geser peta, lalu tekan **Gunakan titik ini** dan simpan alamat. Alamat tertulis tetap perlu diisi. Izin lokasi hanya diperlukan saat memakai **Lokasi saya**.
2. Masukkan satu paket Sotong Kupas Rp64.000 ke keranjang. Pilih Rumah di Kasihan. Jika rute jalan menghasilkan ongkir Rp5.000, totalnya Rp69.000. Pilih Transfer dan buat pesanan. Saat layanan rute gagal, periksa koneksi dan pilih **Coba Lagi**.
3. Keluar dan masuk sebagai penjual. Buka pesanan dan tekan **Terima Pesanan**.
4. Masuk kembali sebagai Ayu. Buka detail pesanan dan tekan **Unggah Bukti**. Pilih JPG, PNG atau PDF contoh hingga 5 MB yang tersedia di emulator. Gunakan referensi mutasi dengan nominal yang sama persis. Jangan gunakan bukti bank pribadi atau mengirim uang.
5. Masuk sebagai super admin. Cocokkan berkas, tujuan simulasi **8800278**, nominal, serta referensi. Setujui hanya bila cocok. Masing-masing mutasi berlaku sekali. Penjual dapat mengirim dan mencatat serah terima. Pembeli mengonfirmasi penerimaan lalu menyimpan nota.
6. Untuk uji tanpa mutasi, pilih COD di Kasihan. Penjual wajib memastikan pelunasan sesuai total. Bukti serah terima bersifat opsional untuk kedua metode.

| Referensi uji | Total termasuk ongkir |
| --- | ---: |
| SC-450 | Rp45.000 |
| SC-500 | Rp50.000 |
| SC-550 | Rp55.000 |
| SC-690 | Rp69.000 |
| SC-950 | Rp95.000 |
| SC-1000 | Rp100.000 |

Jika total berbeda, gunakan keranjang lain yang totalnya cocok dengan mutasi yang masih tersedia atau pilih COD sebelum checkout. Jarak dihitung ulang setiap kali alamat berubah dan ketika pesanan dibuat. Tidak ada payment gateway atau transaksi bank sungguhan.

## Aturan pengiriman dan transaksi

- Contoh pasangan kota dan kecamatan meliputi Bantul / Kasihan dan Sleman / Gamping. Gamping hanya menerima transfer, Kasihan dan Wirobrajan mendukung COD, sedangkan Sewon awalnya nonaktif.
- Server meminta rute jalan OSRM untuk titik toko dan alamat pembeli. Rumus ongkir adalah `floor(jarak_meter / 2000) × Rp5.000`. Hasil untuk 1.999 m, 2.000 m, 3.999 m dan 4.000 m berturut-turut Rp0, Rp5.000, Rp5.000 dan Rp10.000. Jika rute tidak valid atau layanan tidak merespons, checkout ditahan dan stok serta keranjang dipertahankan. Jarak simulasi hanya tersedia di lingkungan pengujian otomatis.
- Pembatalan sebelum pelunasan mengubah status pesanan dan pembayaran menjadi **Dibatalkan**. Status transaksi yang sudah dibayar mengikuti proses pengembalian dana.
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

## Konfigurasi lokal dan pemecahan masalah

**Lokasi MySQL.** Peluncur mencari `mysqld.exe` di instalasi standar MySQL Server 8.0 dan konfigurasi layanan MySQL80. Jika terpasang di tempat lain, tambahkan variabel lingkungan pengguna Windows bernama `MYSQLD` dengan nilai jalur lengkap ke `mysqld.exe`, kemudian buka ulang peluncur. Program memeriksa versi sebelum menjalankan server.

**Basis data.** Peluncur memulai instance lokal MySQL 8.0 pada `127.0.0.1:3307` menggunakan direktori data sendiri di `%LOCALAPPDATA%\SeaCart0278\mysql80`. Port 3306 dan data XAMPP atau layanan MySQL80 lama dibiarkan utuh. Data contoh diisi pada database kosong. Data dari XAMPP tidak disalin. Tampilan di Workbench pada koneksi lama tidak menampilkan data demo ini. Akun aplikasi untuk skema `seacart` dibuat secara lokal. Peluncur membaca kunci publik MySQL dari direktori datanya sendiri.

**Lupa kata sandi MySQL80 lama.** SeaCart 1.2 tidak memerlukannya. Jika akses administrator ke layanan lama memang diperlukan, baca [prosedur resmi untuk Windows](https://dev.mysql.com/doc/refman/8.0/en/resetting-permissions.html). Perubahan kata sandi pada layanan itu dapat memengaruhi aplikasi lain yang masih memakai akun tersebut.

**Port sedang dipakai.** Tutup server SeaCart lama sebelum membuka versi baru. Jika aplikasi lain memakai port 3307, hentikan aplikasi itu hanya jika aman. Untuk menelusuri kendala, periksa pesan pada jendela server. Jangan membagikan isi folder `%LOCALAPPDATA%\SeaCart0278` karena terdapat konfigurasi privat, data MySQL, log inisialisasi dan kunci lokal.

**HTTPS.** Server mendengarkan pada loopback laptop. Emulator Android mengakses `https://10.0.2.2:3000/api/`. Node.js menyiapkan sertifikat khusus untuk laptop ini tanpa keytool. Jalankan Mulai-SeaCart.cmd sebelum membuka proyek Android agar dependensi dan sertifikat siap. Gradle menyalin sertifikat publik dari `%LOCALAPPDATA%\SeaCart0278\https\seacart_local.pem` saat membangun aplikasi debug. Kunci privat tetap di profil pengguna. Aplikasi tidak menerima HTTP. Saat berpindah laptop, jalankan peluncur pada laptop tujuan lalu build kembali lewat Run. Jika sertifikat dua tahunnya kedaluwarsa, hentikan server, ganti nama subfolder `https` di direktori privat SeaCart, lalu ulangi langkah 2 dan 3. Pertahankan folder basis data. Versi rilis memerlukan endpoint HTTPS dengan sertifikat tepercaya tersendiri.

**Konfigurasi manual untuk pengembang.** Untuk memakai instance MySQL 8.0 sendiri, jalankan `npm ci` di `backend`, salin `.env.example` ke `.env`, lalu isi kredensial akun khusus, nama database, jalur kunci publik tepercaya di `DB_PUBLIC_KEY`, dan `JWT_SECRET` acak minimal 32 karakter. Gunakan `npm run db:init` sebelum `npm start`. Inisialisasi menambah kolom deskripsi kategori dan status pembayaran pada skema SeaCart lama. Cadangkan data lebih dulu. Isi deskripsi kategori lama melalui menu admin. Jalur manual ini terpisah dari peluncur Windows.

## Hasil pengujian 30 Desember 2026

Perbaikan 1.2.1 diuji di Linux dengan keytool tidak tersedia. Peluncur berhasil membuat sertifikat, menjalankan MySQL 8.0.46, dan melayani ketiga peran lewat HTTPS saat peluncuran pertama serta kedua. Pengujian emulator di bawah dilakukan pada versi 1.2 sebelum perubahan peluncur. Skrip CMD masih perlu dicoba di Windows.

| Pemeriksaan | Hasil |
| --- | --- |
| Backend MySQL 8.0.46 | 22 tes lulus. Termasuk batas tarif, waktu tunggu habis, stok, transfer Rp69.000, serah terima tanpa foto, refund, pencairan dan migrasi |
| Peluncur dan HTTPS | Inisialisasi baru dan pembukaan kembali berhasil di Linux dengan MySQL 8.0.46. Akun pembeli, penjual dan super admin dapat masuk dan membaca data. Berkas CMD masih perlu dicoba di Windows |
| Android | Build debug dan APK pengujian perangkat berhasil. minSdk 26, targetSdk 35, compileSdk 37.2 |
| Android JVM dan Robolectric API 35 | 14 dari 14 tes lulus, termasuk tampilan tiga peran melalui HTTPS pada server lokal, peta, kategori, formulir, rute gagal, bukti transfer dan serah terima tanpa foto |
| Katalog 100 produk uji | API HTTPS lokal mengembalikan 20 produk per halaman pada 10 percobaan katalog (15–76 ms) dan 10 pencarian (6–17 ms) |
| Emulator Android 9 (API 28) | 2 dari 2 tes instrumentasi lulus. Ketiga peran login lewat HTTPS dan membaca data sesuai haknya. Nota dibuat, disimpan, dibuka ulang, dan akses akun lain ditolak |
| Ulang uji nota saat offline | Lulus tanpa jaringan aktif. Pembacaan melalui FileProvider memeriksa penanda PDF asli. Penilaian visual tata letak nota tetap perlu dilakukan saat demo |

Pengukuran NFR-01 masih perlu dilakukan di Wi-Fi tempat demo dengan 100 produk. Targetnya halaman awal katalog atau hasil pencarian tampil dalam 3 detik pada sedikitnya 9 dari 10 percobaan. Uji server lokal belum mencakup waktu tampilan di layar. Layanan peta dan OSRM memerlukan akses internet. Batas tarif dan kegagalan rute diuji dengan respons terkontrol. Periksa rute jalan asli di lokasi demo.

Untuk pengembang, `npm test` dan `npm run test:integration` dijalankan dari `backend`. Pengujian integrasi menggunakan database acak yang terpisah dan memerlukan izin membuat serta menghapus database uji pada server pengembangan. Tes Android ada di `app/src/test` dan `app/src/androidTest`. Tes peran pada perangkat hanya dijalankan dengan argumen instrumentasi `seacartDemo=true` dan server demo aktif.

## Daftar uji penerimaan SRS

| Uji | Langkah dan hasil yang diharapkan |
| --- | --- |
| UJI-01 | Ayu memasukkan Kakap Merah ke keranjang dan checkout COD di Kasihan. Penjual menerima, memeriksa kemasan, menandai dikirim, memilih apakah akan melampirkan bukti dan mencatat uang sesuai total. Ayu mengonfirmasi, mengunduh nota, lalu membuka ulang dari Akun saat jaringan mati. |
| UJI-02 | Checkout transfer dengan total Rp69.000. Kirim bukti pertama dengan referensi keliru. Admin menolak beserta alasan. Unggah ulang sebelum tenggat dengan SC-690. Admin menyetujui, penjual mengantar, pembeli menyelesaikan dan admin mencatat satu pencairan. Periksa riwayat penjual. |
| UJI-03 | Masukkan satu Udang Windu terakhir ke keranjang Ayu dan Bima. Jalankan tes integrasi serentak. Harapkan satu 201 dan satu 409. Batalkan sebelum kirim dua kali dan cek stok kembali sekali. Ajukan aduan pada pesanan lunas dan pastikan penyelesaian tertahan hingga keputusan admin. |
| UJI-04 | Tambah, cari, buka, ubah dan hapus kategori, zona, alamat, produk, serta item keranjang. Hapus rujukan keranjang sebelum produk, lalu kategori. Periksa penolakan akses akun lain dan penghapusan produk yang pernah dipesan. |
| UJI-05 | Periksa pengujian batas tarif 1.999, 2.000, 3.999 dan 4.000 meter. Harapkan Rp0, Rp5.000, Rp5.000, Rp10.000. Ganti ke Gamping dan cek COD hilang. Periksa kegagalan rute dan tombol Coba Lagi. |
| UJI-06 | Selesaikan pesanan berisi dua produk. Ubah harga satu produk dan habiskan stok produk lainnya. Tekan Pesan Lagi. Periksa harga baru dan alasan item kedua dilewati. |
| UJI-07 | Periksa Perlu Tindakan pada tiap akun selama transaksi. Tinjau pesanan berpindah ke unggah bukti, verifikasi, pengiriman, serah terima, lalu konfirmasi penerimaan sesuai peran. Untuk COD lewati verifikasi transfer. |
| UJI-08 | Jadikan Rumah sebagai alamat utama, buka checkout, pilih Kantor dan periksa estimasi baru. Hapus alamat utama, buka ulang checkout dan pastikan pemilihan alamat diminta. |
| UJI-09 | Pada Produk, ubah stok melalui tombol cepat menjadi 4, 3, 1, lalu 0. Cek Stok Menipis hanya pada 3 dan 1, Stok Habis pada 0, serta tombol tambah ke keranjang menjadi nonaktif. |

## Progres mingguan

| Tanggal | Progres tercatat |
| --- | --- |
| 22 November 2026 | Inisialisasi proyek Android Studio pada 9de1332. |
| 29 Desember 2026 | Implementasi bertahap REST API, MySQL, tampilan tiga peran, transaksi, nota, pengujian dan panduan demo. |
| 30 Desember 2026 | Peta interaktif, perubahan titik saat checkout, deskripsi kategori, validasi, unggah bukti, perbaikan transaksi, peluncur MySQL 8.0, HTTPS dan uji ulang. Pemisahan [repositori API](https://github.com/Miranti20/0278_SeaCart_API/commit/94433e1e8a245000ddbb7326de69e001dce8412d). Build debug Android dari folder terpisah berhasil dan sertifikat publik pada APK cocok dengan sertifikat API. |

Riwayat commit mencatat tanggal pengerjaan aktual. Untuk pembaruan berikutnya, tambahkan baris bertanggal berisi fitur, hasil uji, dan kendala minggu tersebut.

<details>
<summary>Riwayat implementasi per fitur</summary>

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
