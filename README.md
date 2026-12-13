# ClipIncome Public

Aplikasi Android pemantau pendapatan clipping (konten.com / Whop / Ternak Klip)
untuk 3 user, UI sama seperti ClipIncome pribadi.

Arsitektur: Android (Kotlin Compose) -> API Vercel (serverless, folder `api/`)
-> Supabase (tabel `pub_*`, lihat `supabase/001_pub_tables.sql`).
YouTube views diambil server-side; API key hanya di environment variable Vercel.
Tiap user punya token akses sendiri; data terpisah per user.
Login platform clipping memakai akun masing-masing user di aplikasi;
hasil scraping dikirim ke endpoint `POST /api/ingest`.

Env Vercel wajib: `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `YOUTUBE_API_KEY`,
`USER_TOKENS=user1:token1,user2:token2,user3:token3`.

