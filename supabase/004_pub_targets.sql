-- Target tabungan per user ClipIncome publik (bukan bawaan aplikasi).
create table if not exists public.pub_targets (
  user_id text primary key references public.pub_users(id),
  targets jsonb not null default '[]'::jsonb,
  updated_at timestamptz default now()
);
alter table public.pub_targets enable row level security;
create policy pub_api_all on public.pub_targets for all to anon using (true) with check (true);
