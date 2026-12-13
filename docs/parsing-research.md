# Riset parsing analitik (pekerja Bansos DeepSeek, 13 Des 2026)

Catatan: hasil riset model, selector DOM bersifat asumsi dan WAJIB diverifikasi terhadap halaman login nyata sebelum diandalkan. Ekstraksi aplikasi saat ini memakai innerText + tautan YouTube + regex payout.


## konten
# Parsing Analitik Konten.com (WebView Android)

## 1. Struktur Kartu Video (asumsi DOM umum)

```
<div class="video-card" data-id="...">
  <h3 class="campaign-title">Nama Campaign</h3>
  <span class="channel-name">@channel</span>
  <div class="stats">
    <span class="views">139,3 rb</span>
    <span class="payout">Rp225.072</span>
  </div>
  <span class="status approved">Approved</span>  <!-- atau pending -->
  <span class="date">12 Okt 2025</span>
</div>
```

## 2. Strategi: innerText vs DOM Selector

| Aspek | innerText | DOM Selector |
|---|---|---|
| Kecepatan | Cepat, 1 pass | Lambat jika banyak query |
| Robust thd perubahan class | ✅ | ❌ (class berubah = rusak) |
| Ambiguity (angka campur) | ❌ perlu regex | ✅ konteks per elemen |
| Rekomendasi | **Fallback** | **Primary** |

**Pola hybrid (disarankan):**
1. Coba selector DOM (`document.querySelectorAll('.video-card')`).
2. Jika 0 hasil → fallback `document.body.innerText` + regex blok per kartu.
3. Simpan `data-*` attribute sebagai anchor stabil, bukan class.

## 3. Format Angka Indonesia + Regex

**Pola umum:**
- Ribuan: `1.234` (titik)
- Desimal: `1.234,56` (koma)
- Singkatan: `139,3 rb` (ribu), `1,2 jt` (juta), `2,5 M` (miliar)
- Rupiah: `Rp225.072`, `Rp1.234.567,89`

**Regex konkret:**

```javascript
// Rupiah penuh: Rp225.072 atau Rp1.234.567,89
const RE_RUPIAH = /Rp\s?(\d{1,3}(?:\.\d{3})*(?:,\d+)?)/g;

// Angka singkatan: 139,3 rb | 1,2 jt | 2,5 M
const RE_SHORT = /(\d{1,3}(?:,\d+)?)\s?(rb|jt|M|k|m)\b/gi;

// Tanggal: 12 Okt 2025 | 12/10/2025 | 2025-10-12
const RE_DATE = /(\d{1,2})\s(Jan|Feb|Mar|Apr|Mei|Jun|Jul|Agu|Sep|Okt|Nov|Des)\s(\d{4})/i;

// Status
const RE_STATUS = /(Approved|Pending|Ditolak|Rejected)/i;
```

**Normalisasi ke angka murni:**

```javascript
function parseIDNumber(str) {
  let s = str.replace(/Rp\s?/g, '').trim();
  const shortMap = { rb: 1e3, k: 1e3, jt: 1e6, m: 1e9, M: 1e9 };
  const m = s.match(/([\d.,]+)\s?(rb|jt|k|m)\b/i);
  if (m) {
    const num = parseFloat(m[1].replace(/\./g, '').replace(',', '.'));
    return Math.round(num * shortMap[m[2].toLowerCase()]);
  }
  // Penuh: hapus titik ribuan, ganti koma desimal
  return parseFloat(s.replace(/\./g, '').replace(',', '.'));
}
// "Rp225.072" -> 225072
// "139,3 rb"  -> 139300
```

## 4. Halaman Earnings

```
Bisa Dicairkan: Rp1.250.000
Sedang Diproses: Rp340.500
```

```javascript
const RE_EARN = {
  available: /Bisa Dicairkan:?\s*(Rp[\d.,]+)/i,
  processing: /Sedang Diproses:?\s*(Rp[\d.,]+)/i
};
```

## 5. Jebakan & Mitigasi

| Jebakan | Mitigasi |
|---|---|
| **Angka berubah** (views live) | Jangan cache >30 detik; simpan `capturedAt` timestamp; tampilkan "live" |
| **Refresh countdown** (auto-reload) | Deteksi `setInterval`/`location.reload` via `onPageFinished`; pause JS sebelum parse (`webView.settings.javaScriptEnabled` tetap on, tapi parse di `onPageFinished` sekali) |
| **Class berubah A/B test** | Anchor ke `data-*` + fallback innerText |
| **Angka campur dalam 1 elemen** | Pisah per elemen, jangan regex seluruh teks |
| **Status pending berubah jadi approved** | Re-parse on resume; jangan overwrite history |
| **Rp vs IDR vs tanpa simbol** | Normalisasi: hapus `Rp`/`IDR`, treat bare number sebagai rupiah |
| **Koma desimal vs ribuan** | `1.234` = ribuan; `1,234` = desimal (konteks: views pakai rb, payout pakai penuh) |

## 6. Skema JSON Ingest

```json
{
  "schemaVersion": "1.0",
  "capturedAt": "2025-10-17T09:30:00+07:00",
  "source": "konten.com/analitik",
  "earnings": {
    "available": 1250000,
    "processing": 340500
  },
  "videos": [
    {
      "id": "vid-12345",
      "campaign": "Nama Campaign",
      "channel": "@channel",
      "views": 139300,
      "viewsRaw": "139,3 rb",
      "payout": 225072,
      "payoutRaw": "Rp225.072",
      "status": "approved",
      "payoutDate": "2025-10-12",
      "payoutDateRaw": "12 Okt 2025"
    }
  ],
  "parseMethod": "dom_selector",
  "warnings": []
}
```

**Aturan ingest:**
- Simpan `*Raw` + `*Parsed` (audit & re-parse jika format berubah).
- `status` dinormalisasi: `approved|pending|rejected|unknown`.
- `capturedAt` wajib; dedup by `id` + `capturedAt` (jangan overwrite history).
- `warnings[]` untuk nilai gagal parse (jangan drop seluruh record).

## 7. Alur WebView (ringkas)

```
onPageFinished → inject JS parse → JSON ke Java via evaluateJavascript
→ validasi schema → simpan SQLite/Room → tampilkan
```

**Catatan:** Tanpa data pribadi; hanya struktur publik halaman analitik. Jika halaman butuh login, handle session cookie via `CookieManager` sebelum parse.

## whop
# Parsing Dashboard Whop Campaign (Android WebView)

## 1. Struktur Data Campaign
Whop dashboard menampilkan campaign per baris dengan kolom inti:

| Field | Tipe | Contoh |
|---|---|---|
| Campaign name | string | `Summer Launch` |
| Submissions | int | `1,284` |
| Views | int | `45,902` |
| Payout | USD float | `$1,250.75` |
| Status | enum | `Active / Pending / Paid / Rejected` |

## 2. Ekstraksi dari WebView
**Pendekatan: JavaScript injection via `evaluateJavascript()`**

```kotlin
webView.evaluateJavascript("""
  (function() {
    const rows = document.querySelectorAll('[data-campaign-row]');
    return JSON.stringify(Array.from(rows).map(r => ({
      name: r.querySelector('.campaign-name')?.innerText.trim(),
      submissions: r.querySelector('.submissions')?.innerText.trim(),
      views: r.querySelector('.views')?.innerText.trim(),
      payout: r.querySelector('.payout')?.innerText.trim(),
      status: r.querySelector('.status')?.innerText.trim()
    })));
  })()
""") { result -> /* parse JSON */ }
```

**Catatan**: selector harus diverifikasi dari DOM aktual (Whop bisa ubah class). Fallback: `document.body.innerText` + regex.

## 3. Format Angka & Regex
Whop memakai format US: koma ribuan, titik desimal.

```kotlin
// "1,284" -> 1284
fun parseCount(s: String) = s.replace(",", "").toIntOrNull() ?: 0

// "$1,250.75" -> 1250.75
fun parsePayout(s: String) =
    s.replace("$", "").replace(",", "").toDoubleOrNull() ?: 0.0

// Fallback regex dari innerText mentah
val payoutRegex = Regex("""\$?([\d,]+\.?\d*)""")
val countRegex = Regex("""([\d,]+)""")
```

**Trap umum**: `$0.00` (belum dibayar), `--` (data kosong), `1.2K` (format singkat) → handle eksplisit.

## 4. Skema JSON Ingest
```json
{
  "campaigns": [
    {
      "campaign_id": "string",
      "name": "string",
      "submissions": 1284,
      "views": 45902,
      "payout_usd": 1250.75,
      "status": "active",
      "scraped_at": "2025-01-01T12:00:00Z"
    }
  ],
  "source": "whop_dashboard",
  "schema_version": 1
}
```

## 5. Rekomendasi
1. **Prioritas**: `evaluateJavascript` + selector DOM (akurat), regex `innerText` sebagai fallback.
2. **Normalisasi**: simpan angka sebagai numerik (bukan string berformat), status sebagai enum lowercase.
3. **Idempotensi**: `campaign_id` sebagai primary key untuk upsert.
4. **Rate limit**: jangan scrape berlebihan; cache hasil per sesi.
5. **Tanpa data pribadi**: hanya field campaign di atas, jangan tangkap nama user/email.

Butuh contoh implementasi lengkap Kotlin + WebView client?

## ternak
**Asumsi**: saya tidak punya akses live ke app.ternakklip.com, jadi ini kerangka parsing berbasis pola umum situs campaign/klik-earn Indonesia. Verifikasi selector dengan dump DOM nyata sebelum produksi.

## 1. Strategi ekstraksi (Android WebView)

**Jangan scrape HTML mentah**; pakai `evaluateJavascript` setelah `onPageFinished` + delay render (SPA umumnya Vue/React):

```kotlin
webView.evaluateJavascript("""
  (() => {
    const txt = s => (document.querySelector(s)?.innerText || '').trim();
    return JSON.stringify({
      saldo: txt('[class*=saldo], [id*=balance]'),
      campaigns: [...document.querySelectorAll('[class*=campaign], .card, [class*=task]')].map(c => ({
        title: c.querySelector('h3, .title, [class*=judul]')?.innerText?.trim(),
        reward: (c.innerText.match(/Rp\s?[\d.,]+/) || [])[0],
        cta: c.querySelector('a, button')?.href || c.querySelector('button')?.innerText
      }))
    });
  })()
""") { json -> /* parse */ }
```

Alternatif lebih stabil: intercept respons API via `shouldInterceptRequest` (banyak app semacam ini pakai JSON API di belakang; cari endpoint `/api/campaign`, `/api/task`, `/api/user` di Network Inspector Chrome `chrome://inspect`).

## 2. Regex inti

```regex
# Rupiah (format ID: titik ribuan, koma desimal)
Rp\s?(\d{1,3}(?:\.\d{3})*(?:,\d{1,2})?)\b

# Angka polos besar (counter views/klik)
\b\d{1,3}(?:\.\d{3})+\b

# Status Indonesia
\b(Aktif|Selesai|Pending|Ditolak|Menunggu\s?Verifikasi|Dibayar|Berhasil|Gagal|Kadaluarsa)\b

# Tanggal ID
\b\d{1,2}[/\-\s](Jan|Feb|Mar|Apr|Mei|Jun|Jul|Agu|Sep|Okt|Nov|Des)[a-z]*[/\-\s]\d{2,4}\b

# Views/klik "1.2K / 15.432 views"
([\d.,]+)\s*[KM]?\s*(views|klik|kunjungan)

# Link campaign
/campaign/(\d+|[\w-]+)
```

## 3. Normalisasi angka Indonesia

```kotlin
fun parseIdr(s: String): Long {
    val clean = s.replace(Regex("[^\\d,]"), "")
        .replace(',', '.')          // koma = desimal
    // "15.000" -> hapus titik ribuan dulu:
    val noThousand = s.replace(Regex("\\.(?=\\d{3}\\b)"), "").replace(Regex("[^\\d,]"), "")
    return (if (noThousand.contains(',')) noThousand.replace(',', '.')
            else noThousand).toDoubleOrNull()?.toLong() ?: 0L
}
```

Jebakan: `1.500` = seribu lima ratus (bukan 1.5); `1,5jt` = 1.500.000; suffix `K`/`rb`/`jt`/`M`.

## 4. Skema JSON ingest

```json
{
  "schema": "ternakklip.ingest/v1",
  "fetched_at": "2025-01-01T00:00:00+07:00",
  "account": {
    "balance_idr": 150000,
    "min_withdraw_idr": 50000,
    "status": "aktif"
  },
  "campaigns": [
    {
      "id": "cmp-123",
      "title": "Tonton Video 30 Detik",
      "type": "view|click|survey|referral",
      "reward_idr": 250,
      "quota_total": 1000,
      "quota_remaining": 340,
      "views": 15432,
      "status": "aktif",
      "deadline": "2025-01-15",
      "url": "https://app.ternakklip.com/campaign/123"
    }
  ],
  "submissions": [
    {
      "campaign_id": "cmp-123",
      "submitted_at": "2025-01-01T10:30:00+07:00",
      "status": "pending|approved|rejected|paid",
      "reward_idr": 250,
      "proof_url": null
    }
  ],
  "payouts": [
    {
      "amount_idr": 150000,
      "method": "dana|gopay|bank",
      "requested_at": "2025-01-01",
      "status": "pending|processed|rejected"
    }
  ]
}
```

## 5. Jebakan utama

1. **SPA render lambat**: `onPageFinished` fire sebelum data fetch; polling `document.readyState` + `MutationObserver` atau retry 3x @500ms.
2. **Angka terformat lokal**: jangan `Integer.parseInt` langsung; selalu normalisasi (§3).
3. **Counter animasi**: innerText bisa "0" saat transisi; ambil setelah idle.
4. **Anti-bot**: rate-limit, token CSRF di form, cookie session; kirim `User-Agent` WebView asli, jangan spoof curl.
5. **Status bilingual/campur**: "Paid"/"Dibayar" bisa campur; normalisasi ke enum.
6. **Selector berubah**: pin ke `data-*` attribute atau struktur semantik, bukan class hash CSS-module (`css-1x2y3z`).
7. **Lazy load list**: scroll trigger; inject `window.scrollTo(0, document.body.scrollHeight)` berulang.
8. **ToS**: pastikan scraping tidak melanggar ketentuan situs; hanya data akun sendiri, tanpa data pribadi pihak ketiga.

**Langkah berikutnya**: dump DOM nyata via `chrome://inspect` → kirim snippet HTML-nya, saya petakan selector final + tulis parser Kotlin lengkap.