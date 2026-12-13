# ClipIncome Public

Aplikasi Android pemantau pendapatan clipping (konten.com / Whop / Ternak Klip)
untuk 3 user. UI sama seperti ClipIncome pribadi: Beranda, Grafik, Channel,
Submit, Lainnya (Target + Pengaturan).

| Beranda | Grafik | Channel |
|---|---|---|
| ![Beranda](screenshots/beranda.png) | ![Grafik](screenshots/grafik.png) | ![Channel](screenshots/channel.png) |

| Submit | Lainnya | Pengaturan |
|---|---|---|
| ![Submit](screenshots/submit.png) | ![Lainnya](screenshots/lainnya.png) | ![Pengaturan](screenshots/pengaturan.png) |

> Screenshot di atas memakai data contoh.

## Cara pakai

1. **Install APK** — unduh APK terbaru dari [GitHub Releases](https://github.com/devcoderama/clipincome-public/releases),
   izinkan install dari sumber tidak dikenal bila diminta Android.
2. **Isi token akses** — aplikasi langsung membuka halaman token; tempel token
   akses yang diberikan operator, tekan **Simpan token**. Token salah =
   aplikasi terkunci di halaman itu. Token benar = langsung masuk Beranda.
   Token tiap user berbeda dan data tiap user terpisah.
3. **Login platform clipping** — tab **Lainnya → Akun Campaign**, tekan
   **Login / Buka** pada konten.com / Whop / Ternak Klip. Login dibuka
   layar penuh seperti tab baru di dalam aplikasi; sesudah login berhasil
   kamu otomatis kembali ke Akun Campaign dengan status **Tersambung ✓**.
   Login memakai **akunmu sendiri**, sesi tersimpan di HP dan bertahan
   sesudah aplikasi update. Sesudah login berhasil aplikasi **langsung
   sinkron sendiri**; sinkron otomatis juga jalan saat aplikasi dibuka.
   Data analitik (video yang sudah di-submit, status, estimasi payout,
   bisa dicairkan) diambil dari sesimu dan dikirim ke API. Tombol **Buka**
   membuka halaman platform tanpa menutup sendiri.
4. **Refresh / sinkron manual** — ikon refresh kanan atas Beranda menyinkron
   semua platform tersambung + memuat ulang data; tombol **Sinkron** per
   platform ada di Akun Campaign.
   Views YouTube realtime diambil server, bukan dari HP.
5. **Tambah video belum submit via URL** — tab **Submit**, gulir ke bawah, isi form
   **Pantau video via URL**: tempel URL YouTube, nama campaign, dan ambang
   min CPM (views), lalu tekan **Pantau**. Judul, channel, dan views diambil
   otomatis. Video yang belum submit hanya masuk dari URL manual ini;
   daftar dari analitik campaign hanya berisi video yang sudah di-submit.
   Bila video manual itu nanti muncul di analitik (sudah di-submit), data
   disambungkan berdasarkan video ID — tidak dobel.
6. **Baca progress ambang** — di tab Submit, tiap video menampilkan views
   realtime dan persen ambang: **≥80% = early submit**, **≥100% = siap submit**.
7. **Target** — tab **Lainnya → Target**: tambah/edit/hapus target tabungan
   (nama, nominal, deadline, gambar sendiri), progress mengikuti pendapatan.
8. **Tema & wallpaper** — tab **Lainnya → Pengaturan**: pilih tema warna dan
   pasang wallpaper dari galeri.

Angka di aplikasi berlabel sumber (analitik platform vs views YouTube
realtime). **Proyeksi pendapatan bukan uang tunai** — uang yang benar-benar
bisa ditarik adalah angka "Bisa dicairkan" dari platform.

## Arsitektur

Android (Kotlin Compose, folder `android/`) → API Vercel (serverless, folder
`api/`) → Supabase project khusus ClipIncome publik (tabel `pub_*`, skema di
`supabase/001_pub_tables.sql`).

- YouTube API key hanya di environment variable Vercel, tidak di APK/repo.
- Key database hanya di environment variable Vercel.
- Env Vercel wajib: `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `YOUTUBE_API_KEY`,
  `USER_TOKENS=user1:token1,user2:token2,user3:token3`.
- Endpoint: `GET /api/health`, `GET /api/data`, `POST /api/ingest`,
  `POST /api/track` (header `Authorization: Bearer <token user>`).
