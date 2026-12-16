-- Budget Habis per video (17 Des 2026): kartu analitik konten.com
-- berlabel Budget Habis = Views Berjalan hangus tidak dibayar,
-- est_payout adalah angka final Sedang/Berhasil Diproses saja.
-- Jalankan di SQL Editor project Supabase ClipIncome publik
-- (zbfuvyurcswwayncgrgb), BUKAN project pribadi Rams.
alter table public.pub_reports
  add column if not exists budget_habis boolean default false;
