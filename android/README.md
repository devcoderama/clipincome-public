# ClipIncome — catatan penghasilan clipping (Android)

Aplikasi Android native (Kotlin + Jetpack Compose, Material 3) buat memantau
penghasilan clipping konten.com + Whop. Tampilan mengikuti referensi
**iSpend** (bottom nav Beranda/Grafik/Channel/Pengaturan, kartu hero biru,
kategori emoji di lingkaran pastel), data murni dari database sendiri.

## Data

- Sumber: Supabase proyek mac-muse-dashboard, tabel `public.daily_reports`
  dan `public.channels` (REST + anon key, dibatasi RLS).
- Tabel itu cermin Google Sheets laporan harian; diisi `sheet-sync`
  tiap 15 menit dari VM utama. Aplikasi hanya membaca.
- Anon key **tidak ada di repo**: disuntikkan saat build lewat
  `-PsupabaseAnonKey=...` ke `BuildConfig`.

## Build

Butuh JDK 17, Android SDK 34, Gradle 8.7.

```sh
gradle assembleRelease \
  -PsupabaseAnonKey=<anon key> \
  -PreleaseStoreFile=<keystore> \
  -PreleaseStorePassword=... \
  -PreleaseKeyAlias=clipincome \
  -PreleaseKeyPassword=...
```

Di VM utama Rams: `~/workspace/android-build/build-clip-income.sh`
(membaca anon key dari `~/workspace/mac-muse-dashboard/.env`, keystore
persisten di `~/workspace/android-build/signing/clip-income-release.jks`).

## Layar

- **Beranda** — total approved, cair berikutnya, bulan ini, pending,
  sumber per platform, penghasilan terbaru (ketuk = buka video).
- **Grafik** — donut per campaign, batang per tanggal cair, channel teratas.
- **Channel** — semua channel + total approved; ketuk buat detail video.
- **Pengaturan** — sumber data, muat ulang, tentang.

Release APK diterbitkan di GitHub Releases repo ini (tag `clipincome-vX.Y.Z`).
