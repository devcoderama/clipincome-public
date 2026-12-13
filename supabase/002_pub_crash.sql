-- Report crash/error aplikasi ClipIncome publik.
-- Aplikasi HANYA POST /api/crash (Vercel, token user); API menulis ke sini.
-- Tidak ada kredensial database di APK.
create table if not exists public.pub_crash (
  id bigint generated always as identity primary key,
  user_id text not null,
  kind text not null,            -- crash / sync_error
  platform text,
  stage text,
  message text,
  stack text,
  app_version text,
  device text,
  created_at timestamptz default now()
);
alter table public.pub_crash enable row level security;
create policy pub_api_all on public.pub_crash for all to anon using (true) with check (true);
