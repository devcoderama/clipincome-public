# Tes parser sinkron (v0.1.4, 13 Des 2026)

Parser JS di `android/.../scrape.kt` (`SCRAPE_JS`, tanpa selector class:
anchor video → ancestor kartu terkecil memuat status → parse baris teks)
dites persis sama di Chromium lokal: `node docs/test-parser.js`.

Fixture konten.com = 15 kartu nilai nyata sinkron analitik 13 Des 17:43 WIB
(10 Approved, 5 Pending, Bisa Dicairkan Rp225.072, Sedang Diproses Rp500.866).
Hasil: **ALL PASS** — 15 kartu terbaca, total estimasi payout Rp732.919,
views per kartu benar (mis. Karomah 32.240, KlipUnik 10), campaign + channel
terbaca semua. Whop: 1 kartu, views US 1,500 → 1500, balance $12 terbaca.
Ternak Klip: 2 kartu (YouTube + Instagram), status Menunggu → Pending.

Catatan jujur: struktur HTML fixture generik (parser memang tidak bergantung
class situs); DOM halaman login nyata konten.com/Whop/Ternak belum diverifikasi
langsung dari aplikasi — verifikasi akhir saat Rams sinkron di HP. Bila 0 kartu
terbaca, aplikasi menampilkan error jelas, bukan diam.
