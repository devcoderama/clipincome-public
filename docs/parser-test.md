# Tes parser + API sinkron (v0.1.5, 13 Des 2026)

Bug v0.1.4 di HP Rams: sinkron konten.com 0 kartu + WebView Buka gelap/blur.
Penyebab: WebView sinkron 1dp (SPA + IntersectionObserver tidak me-render
kartu lazy di viewport 1dp) dan WebView yang sama direbut Dialog Buka +
overlay sinkron bersamaan.

Perbaikan v0.1.5:
- Jalur utama API langsung (ide Rams): konten.com
  `GET https://gateway.konten.com/api/tracked-videos?scope=self` dengan
  Bearer access token Supabase auth dari localStorage sesi WebView;
  Ternak Klip `GET https://app.ternakklip.com/api/v1/me/videos?page=N&limit=15`
  pagination sampai habis, token dari cookie/localStorage sesi WebView.
  Token hanya dipakai di HP, tidak dikirim ke server ClipIncome.
  Endpoint terverifikasi ada (401 tanpa auth). Bentuk respons nyata belum
  dibuktikan dari sesi login (butuh browser FufUkAfa / tes HP Rams);
  parser JSON fleksibel terhadap nama field umum.
- Payout konten.com diambil dari halaman clipper-earnings sesudah API.
- Fallback scraping halaman: WebView ukuran layar nyata di belakang
  overlay loading, scroll bertahap, polling maks 45 detik, parser
  multi-strategi (anchor video ATAU kartu berstatus + video_id dari
  thumbnail/atribut), pesan error membawa debug halaman.
- WebView: viewport mobile, force-dark mati, latar putih, tombol Buka
  dikunci selama sinkron (tidak rebutan WebView).

Tes parser `node docs/test-parser.js`: ALL PASS — fixture anchor 15 kartu
(10 Approved + 5 Pending, total Rp732.919) DAN varian tanpa anchor
(thumbnail ytimg + status Indonesia) 15 kartu, total sama. Whop + Ternak
fixture lolos. DOM/respons nyata sesi login belum terverifikasi langsung.
