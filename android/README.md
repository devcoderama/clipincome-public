# ClipIncome Public — Android

Aplikasi Android native (Kotlin + Jetpack Compose, Material 3) buat memantau
penghasilan clipping konten.com + Whop + Ternak Klip. UI sama persis dengan
ClipIncome pribadi: bottom nav Beranda/Grafik/Channel/Submit/Lainnya, kartu
hero biru, donut per campaign, tema (Biru iSpend, Gelap, Sakura, Ungu,
Emerald, Sunset, Merah, Hitam Emas) dan wallpaper custom dari galeri.

## Data

- Aplikasi membaca API ClipIncome (Vercel) dengan token akses per user.
- Database Supabase khusus ClipIncome publik ada di belakang API; key
  database dan YouTube API key hanya di server, tidak di aplikasi/repo.
- Login konten.com/Whop/Ternak memakai akun masing-masing user; video yang
  belum di-submit dipantau manual via URL di tab Submit.

## Build

Butuh JDK 17, Android SDK 34, Gradle 8.7. Keystore tidak ada di repo:

```sh
CLIPINCOME_KEYSTORE=/path/key.jks CLIPINCOME_KEYSTORE_PASS=... ./build.sh
```

## Layar

- **Beranda** — total approved, cair berikutnya, bulan ini, menunggu review,
  bisa dicairkan, sumber per platform, penghasilan terbaru.
- **Grafik** — donut per campaign, bar per tanggal cair, channel teratas.
- **Channel** — semua channel + total approved; ketuk buat detail video.
- **Submit** — video belum di-submit + progress ambang + pantau via URL.
- **Lainnya** — Target tabungan dan Pengaturan (tema, wallpaper, token, data).
