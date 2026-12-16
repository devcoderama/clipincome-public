// Tes Budget Habis (17 Des 2026): mirror logika scrape.kt
// buildApiPayloadFromBody + api/index.js effectiveEst + data.kt
// projectedOf. Kartu Karomah Budget Habis: est final = Sedang/
// Berhasil Diproses, Views Berjalan hangus Rp2.475.367 tidak dihitung.
const assert = require('assert');

function isBudgetHabis(node, depth = 0) {
  if (node == null || depth > 4) return false;
  if (typeof node === 'string') {
    return /budget habis|budget_exhausted|budget exhausted/i.test(node);
  }
  if (Array.isArray(node)) return node.some(v => isBudgetHabis(v, depth + 1));
  if (typeof node === 'object') {
    return Object.entries(node).some(([k, v]) =>
      (v === true && /budget/i.test(k) && /habis|exhaust|ended|closed/i.test(k)) ||
      isBudgetHabis(v, depth + 1));
  }
  return false;
}
// effectiveEst api/index.js (sesudah fix)
function effectiveEst(r) {
  const est = Number(r.est_payout) || 0;
  if (r.budget_habis === true || r.budget_habis === 'true') return est;
  if (String(r.platform || '').toLowerCase() !== 'konten.com') return est;
  const views = Number(r.views) || 0, min = Number(r.min_cpm) || 0;
  const payMin = Number(r.pay_at_min) || 0, full = Number(r.full_cpm) || 0;
  const payFull = Number(r.pay_at_full) || 0;
  if (!views || !min || !payMin || views < min) return est;
  const hitung = (full && payFull && views >= full)
    ? Math.floor(views * payFull / full)
    : Math.floor(views * payMin / min);
  return Math.max(est, hitung);
}
// Tarif Karomah: min 1000 pay 2400, full 10000 pay 48000 (Rp4,8/view penuh)
const tarif = { platform: 'konten.com', min_cpm: 1000, pay_at_min: 2400, full_cpm: 10000, pay_at_full: 48000 };
// [video, views, est aman kartu, hangus] — data live 17 Des 00:21 WIB
const karomah = [
  ['JMnaprbsF3M', 459317, 277709, 1675603],
  ['59k', 59504, 265608, 20011],
  ['03aPd743oIM', 42802, 17877, 187572],
  ['u66OVUmjr1o', 29984, 3374, 140549],
  ['-TMWtH8SLXA', 27496, 9518, 128781],
  ['mz7kUbCXBy4', 1475, 3297, 0],
  ['mediareactor', 1273, 3044, 0],
  ['mantul', 1271, 3048, 0],
  ['hore', 32530, 153259, 0],
  ['gokil', 33220, 155360, 0],
  ['e1pP-HWh9Us', 5806, 0, 13934],
  ['RDlNIi4b2C0', 1109, 0, 2661],
  ['ZM4D0SVtfc0', 1208, 0, 2514],
  ['u0xKzRNGeSc', 29061, 0, 139492],
  ['srRT_hs0n6c', 33366, 0, 160156],
  ['7eDsY42dQOQ', 1706, 0, 4094],
];
const hangusTotal = karomah.reduce((s, r) => s + r[3], 0);
assert.strictEqual(hangusTotal, 2475367);
// SEBELUM fix: effectiveEst views x tarif menghitung yang hangus
const sebelum = karomah.reduce((s, r) =>
  s + effectiveEst({ ...tarif, views: r[1], est_payout: r[2] }), 0);
// SESUDAH fix: budget_habis -> est aman saja
const sesudah = karomah.reduce((s, r) =>
  s + effectiveEst({ ...tarif, views: r[1], est_payout: r[2], budget_habis: true }), 0);
const amanTotal = karomah.reduce((s, r) => s + r[2], 0);
assert.strictEqual(sesudah, amanTotal);
console.log('sebelum', sebelum, 'sesudah', sesudah, 'turun', sebelum - sesudah);
// Turun >= hangus: hitungan lama views x tarif bahkan melebihi
// aman+hangus (views analitik > views payout, mis. viral
// 459.317x4,8=2.204.721 vs aman+hangus 1.953.312).
assert.ok(sebelum - sesudah >= hangusTotal,
  'turun harus minimal sebesar yang hangus Rp2.475.367');
// Deteksi label di berbagai bentuk respons
assert.ok(isBudgetHabis({ display_status: 'Budget Habis' }));
assert.ok(isBudgetHabis({ campaign: { status_label: 'budget habis' } }));
assert.ok(isBudgetHabis({ budget_exhausted: true }));
assert.ok(!isBudgetHabis({ display_status: 'approved', campaign_title: 'Teh Pucuk' }));
// Video normal tidak berubah: Teh Pucuk 33964 views est naik views x 6,4
const normal = effectiveEst({ platform: 'konten.com', views: 33964, est_payout: 6115,
  min_cpm: 1000, pay_at_min: 3200, full_cpm: 10000, pay_at_full: 64000 });
assert.strictEqual(normal, Math.floor(33964 * 64000 / 10000));
console.log('ALL PASS budget habis: total Karomah aman Rp' + sesudah +
  ', hangus Rp' + hangusTotal + ' tidak dihitung');
