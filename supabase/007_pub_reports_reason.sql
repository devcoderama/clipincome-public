-- Alasan ditolak/ditinjau per video (25 Des 2026, permintaan Rams:
-- popup video ditolak menampilkan alasan penolakan dari platform).
-- Jalankan di SQL Editor project Supabase ClipIncome publik
-- (zbfuvyurcswwayncgrgb), BUKAN project pribadi Rams.
alter table public.pub_reports add column if not exists reason text;
