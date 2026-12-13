-- ClipIncome publik (3 user) — tabel terpisah, tidak mengganggu tabel pribadi.
-- Jalankan sekali di SQL Editor project Supabase BARU khusus ClipIncome publik.
-- JANGAN jalankan di project pribadi Rams.
create table if not exists public.pub_users (
  id text primary key,               -- user1/user2/user3
  token_hash text not null,          -- sha256 token akses API
  created_at timestamptz default now()
);
create table if not exists public.pub_reports (
  id bigint generated always as identity primary key,
  user_id text not null references public.pub_users(id),
  platform text not null,            -- konten.com / whop / ternak
  campaign text, channel text, title text, video_url text,
  video_id text, views bigint, status text,
  est_payout bigint, min_cpm int, full_cpm int,
  pay_at_min bigint, pay_at_full bigint,
  upload_time text, report_date date,
  updated_at timestamptz default now(),
  unique (user_id, video_id)
);
create table if not exists public.pub_channels (
  id bigint generated always as identity primary key,
  user_id text not null references public.pub_users(id),
  name text, handle text, platform text,
  total_video int, total_subs int, total_views bigint, channel_url text,
  unique (user_id, name)
);
create table if not exists public.pub_payout (
  user_id text primary key references public.pub_users(id),
  bisa_dicairkan bigint, sedang_diproses bigint,
  updated_at timestamptz default now()
);
alter table public.pub_users enable row level security;
alter table public.pub_reports enable row level security;
alter table public.pub_channels enable row level security;
alter table public.pub_payout enable row level security;

-- Anon key HANYA ada di env Vercel (tidak di APK/repo), jadi policy anon
-- dibuka untuk API; otorisasi per-user dilakukan API via token user.
create policy pub_api_all on public.pub_users for all to anon using (true) with check (true);
create policy pub_api_all on public.pub_reports for all to anon using (true) with check (true);
create policy pub_api_all on public.pub_channels for all to anon using (true) with check (true);
create policy pub_api_all on public.pub_payout for all to anon using (true) with check (true);
