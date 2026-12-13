-- Detail video + tanggal status/cair dari API tracked-videos.
alter table public.pub_reports add column if not exists status_date date;
alter table public.pub_reports add column if not exists payout_date date;
alter table public.pub_reports add column if not exists description text;
alter table public.pub_reports add column if not exists thumbnail_url text;
