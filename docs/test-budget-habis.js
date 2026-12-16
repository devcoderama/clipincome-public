// Tes Budget Habis (17 Des 2026): mirror logika scrape.kt
// buildApiPayloadFromBody + api/index.js effectiveEst + data.kt
// projectedOf. Kartu Karomah Budget Habis: est final = Sedang/
// Berhasil Diproses, Views Berjalan hangus Rp2.475.367 tidak dihitung.
const assert = require('assert');

// Mirror isBudgetHabis scrape.kt v0.1.19 (konteks key diteruskan).
function isBudgetHabis(node, depth = 0, ctx = '') {
  if (node == null || depth > 5) return false;
  const norm = s => String(s).replace(/([a-z0-9])([A-Z])/g, '$1 $2')
    .toLowerCase().replace(/[_-]+/g, ' ').replace(/\s+/g, ' ').trim();
  const habisWords = ['habis', 'exhausted', 'depleted', 'ended',
    'completed', 'closed', 'selesai', 'finished'];
  if (typeof node === 'string') {
    const v = norm(node);
    return v.includes('budget habis') || v.includes('budget exhausted') ||
      ((ctx.includes('budget') || ctx.includes('campaign')) &&
        (habisWords.includes(v) ||
          (/(^| )(status|state|label)( |$)/.test(ctx) &&
            v.split(' ').some(w => habisWords.includes(w)))));
  }
  if (typeof node === 'boolean') {
    return node && ((ctx.includes('budget') && habisWords.some(w => ctx.includes(w))) ||
      (ctx.includes('campaign') &&
        ['ended', 'closed', 'finished', 'completed', 'selesai'].some(w => ctx.includes(w))));
  }
  if (typeof node === 'number') {
    return node === 0 && ctx.includes('budget') &&
      ['remaining', 'left', 'tersisa', 'sisa'].some(w => ctx.includes(w));
  }
  if (Array.isArray(node)) return node.some(v => isBudgetHabis(v, depth + 1, ctx));
  if (typeof node === 'object') {
    return Object.entries(node).some(([k, v]) => {
      const kNorm = norm(k);
      const childCtx = ctx ? ctx + ' ' + kNorm : kNorm;
      if (typeof v === 'string' && v.trim() && kNorm.includes('budget') &&
        (kNorm.includes('exhaust') || kNorm.includes('habis')) &&
        kNorm.includes('at')) return true;
      if (v === false && kNorm.includes('budget') &&
        (kNorm.includes('available') || kNorm.includes('active'))) return true;
      if (typeof v === 'string' && v.trim() !== '' && Number(v) === 0 &&
        childCtx.includes('budget') &&
        ['remaining', 'left', 'tersisa', 'sisa'].some(w => childCtx.includes(w))) return true;
      return isBudgetHabis(v, depth + 1, childCtx);
    });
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
// Bentuk enum yang lolos v0.1.18 (gagal di HP Rams 17 Des 02:08):
assert.ok(isBudgetHabis({ status: 'budget_habis' }));
assert.ok(isBudgetHabis({ display_status: 'BudgetHabis' }));
assert.ok(isBudgetHabis({ budget_status: 'exhausted' }));
assert.ok(isBudgetHabis({ budget_state: 'habis' }));
assert.ok(isBudgetHabis({ remaining_budget: 0 }));
assert.ok(isBudgetHabis({ budget_remaining: 0 }));
assert.ok(isBudgetHabis({ sisa_budget: '0' }));
assert.ok(isBudgetHabis({ budget: { remaining: 0 } }));
assert.ok(isBudgetHabis({ campaign: { status: 'selesai' } }));
assert.ok(isBudgetHabis({ campaign_status: 'finished' }));
assert.ok(isBudgetHabis({ campaign: { is_ended: true } }));
assert.ok(isBudgetHabis({ budget_exhausted_at: '2026-12-17T00:00:00Z' }));
assert.ok(isBudgetHabis({ budget_available: false }));
// Video normal TIDAK tertandai:
assert.ok(!isBudgetHabis({ review_status: 'approved', display_status: 'approved',
  campaign_title: 'Teh Pucuk Harum Lychee', budget_remaining: 20,
  campaign: { status: 'active', title: 'Teh Pucuk' } }));
assert.ok(!isBudgetHabis({ status: 'pending', campaign: { status: 'active' },
  remaining_budget: 1500000 }));
assert.ok(!isBudgetHabis({ campaign_title: 'Promo Selesai Besok', status: 'approved' }));
assert.ok(!isBudgetHabis({ budget_exhausted: false, campaign_ended: false }));
// Ingest API: budget_habis memaksa tarif null (mirror api/index.js)
function ingestRow(r) {
  return { ...r, ...(r.budget_habis === true || r.budget_habis === 'true'
    ? { min_cpm: null, full_cpm: null, pay_at_min: null, pay_at_full: null } : {}),
    est_payout: effectiveEst(r) };
}
const bhRow = ingestRow({ ...tarif, views: 459317, est_payout: 277709, budget_habis: true });
assert.strictEqual(bhRow.min_cpm, null);
assert.strictEqual(bhRow.pay_at_full, null);
assert.strictEqual(bhRow.est_payout, 277709);
// Tanpa kolom budget_habis pun (migrasi belum jalan), tarif null
// membuat effectiveEst data tersimpan = est aman mentah.
assert.strictEqual(effectiveEst({ ...bhRow, budget_habis: undefined }), 277709);
// Video normal tidak berubah: Teh Pucuk 33964 views est naik views x 6,4
const normal = effectiveEst({ platform: 'konten.com', views: 33964, est_payout: 6115,
  min_cpm: 1000, pay_at_min: 3200, full_cpm: 10000, pay_at_full: 64000 });
assert.strictEqual(normal, Math.floor(33964 * 64000 / 10000));
console.log('ALL PASS budget habis: total Karomah aman Rp' + sesudah +
  ', hangus Rp' + hangusTotal + ' tidak dihitung');

// Mirror mergeBudgetHabis scrape.kt v0.1.20: kartu analitik Budget
// Habis mengoreksi baris API per video_id (est aman + tarif null);
// campaign habis menandai baris campaign sama tanpa mengubah est
// baris yang id-nya tidak cocok.
function mergeBudgetHabis(apiRows, cardRows) {
  const byId = {}, campaigns = new Set();
  for (const r of cardRows) {
    if (!r.budget_habis) continue;
    if (r.video_id && !r.video_id.startsWith('syn_')) byId[r.video_id] = r;
    if (r.campaign) campaigns.add(r.campaign.trim().toLowerCase());
  }
  return apiRows.map(row => {
    const card = byId[row.video_id];
    const camp = campaigns.has((row.campaign || '').trim().toLowerCase());
    if (!card && !camp) return row;
    const out = { ...row, budget_habis: true, min_cpm: null, full_cpm: null,
      pay_at_min: null, pay_at_full: null };
    if (card) out.est_payout = card.est_payout ?? 0;
    return out;
  });
}
const apiRows = karomah.map((r, i) => ({ ...tarif, video_id: 'vid' + i,
  campaign: 'Karomah Insani', views: r[1], est_payout: r[2] + r[3] }));
const cardRows = karomah.map((r, i) => ({ video_id: 'vid' + i,
  campaign: 'Karomah Insani', budget_habis: true, est_payout: r[2] }));
const merged = mergeBudgetHabis(apiRows, cardRows);
assert.strictEqual(merged.reduce((s, r) => s + effectiveEst(r), 0), amanTotal);
assert.ok(merged.every(r => r.min_cpm === null && r.budget_habis));
// Kartu sintetis saja: campaign tertandai, est tidak dikarang.
const synth = mergeBudgetHabis(apiRows.slice(0, 1),
  [{ video_id: 'syn_x', campaign: 'Karomah Insani', budget_habis: true, est_payout: 0 }]);
assert.strictEqual(synth[0].budget_habis, true);
assert.strictEqual(synth[0].est_payout, apiRows[0].est_payout);
// Campaign lain tidak ikut tertandai.
const teh = mergeBudgetHabis([{ ...tarif, video_id: 't1', campaign: 'Teh Pucuk',
  views: 33964, est_payout: 6115 }], cardRows);
assert.strictEqual(teh[0].budget_habis, undefined);
console.log('ALL PASS merge analitik v0.1.20');

// ---- v0.1.21: regresi sinkron Rams 17 Des 05:15 balik Rp4.057.335 ----
// Penyebab: buildIngestPayload membuang kartu syn_* Budget Habis
// sebelum merge (merge terima 0 kartu), dan merge campaign-saja
// tidak menurunkan est tier. Fix: syn_* habis dipertahankan buat
// merge, matching channel+views, sentinel est=-1, guard server
// mengunci baris aman dari sinkron berikutnya.
function mergeV21(apiRows, cardRows) {
  const cards = cardRows.filter(r => r.budget_habis);
  const campaigns = new Set(cards.map(r => (r.campaign || '').trim().toLowerCase())
    .filter(c => c && c !== 'budget habis'));
  const used = new Set();
  const normH = v => String(v || '').trim().toLowerCase().replace(/^@/, '');
  return apiRows.map(row => {
    let best = -1, bestScore = 0;
    cards.forEach((card, idx) => {
      if (used.has(idx)) return;
      const score =
        (card.video_id && !card.video_id.startsWith('syn_') &&
          card.video_id === row.video_id) ? 100 :
        (normH(card.channel) && normH(card.channel) === normH(row.channel) &&
          row.views > 0 && card.views === row.views) ? 90 :
        (row.views > 0 && card.views === row.views &&
          cards.filter(c => c.views === row.views).length === 1) ? 80 : 0;
      if (score > bestScore) { bestScore = score; best = idx; }
    });
    const card = best >= 0 ? cards[best] : null;
    if (card) used.add(best);
    const camp = campaigns.has((row.campaign || '').trim().toLowerCase());
    if (!card && !camp && !row.budget_habis) return row;
    const out = { ...row, budget_habis: true, min_cpm: null, full_cpm: null,
      pay_at_min: null, pay_at_full: null };
    out.est_payout = card ? (card.est_payout ?? 0) : -1;
    return out;
  });
}
// Kartu syn_* channel+views (bentuk nyata analitik tanpa id asli)
const channels = ['faktaunik-v7','klipviral-d1b','klipasik-z7p','klipheboh-f8q',
  'mediareactor','kliprameid','klipmantul-n3d','klipgokil-y3i','kliphoreid'];
const apiV21 = karomah.map((r, i) => ({ ...tarif, video_id: 'vid' + i,
  campaign: 'Karomah Insani', channel: channels[i % channels.length],
  views: r[1], est_payout: Math.floor(r[1] * 4.8) }));
const cardV21 = karomah.map((r, i) => ({ video_id: 'syn_' + i,
  campaign: 'Karomah Insani', channel: '@' + channels[i % channels.length],
  views: r[1], budget_habis: true, est_payout: r[2] }));
const mergedV21 = mergeV21(apiV21, cardV21);
assert.strictEqual(mergedV21.reduce((s, r) => s + r.est_payout, 0), amanTotal);
// Campaign-saja tanpa kartu cocok -> sentinel -1, bukan est tier
const campOnly = mergeV21(apiV21.slice(0, 1),
  [{ video_id: 'syn_x', campaign: 'Karomah Insani', channel: '@lain',
     views: 999, budget_habis: true, est_payout: 123 }]);
assert.strictEqual(campOnly[0].est_payout, -1);
// Guard server mirror api/index.js ingest
function guardIngest(prev, r) {
  const locked = prev && prev.platform === 'konten.com' &&
    (prev.budget_habis === true ||
      (prev.min_cpm == null && prev.pay_at_min == null &&
        (prev.status === 'Approved' || prev.status === 'Paid')));
  const habis = r.budget_habis === true;
  if (!locked && !habis) return { ...r, est_payout: effectiveEst(r) };
  const prevEst = prev ? (Number(prev.est_payout) || 0) : null;
  let est;
  if (Number(r.est_payout) < 0) est = prevEst ?? 0;
  else if (habis && prevEst != null && locked) est = Math.min(Number(r.est_payout) || 0, prevEst);
  else if (!habis && locked) est = prevEst;
  else est = Number(r.est_payout) || 0;
  return { ...r, budget_habis: true, min_cpm: null, full_cpm: null,
    pay_at_min: null, pay_at_full: null, est_payout: est };
}
// Simulasi sinkron penuh DUA KALI: DB terkunci aman, aplikasi
// (versi lama sekalipun) mengirim est tier + tarif lagi.
let db = mergedV21.map(r => ({ ...r, status: 'Approved' }));
for (let sync = 0; sync < 2; sync++) {
  db = db.map((prev, i) => guardIngest(prev, apiV21[i]));
  assert.strictEqual(db.reduce((s, r) => s + effectiveEst(r), 0), amanTotal,
    'sinkron ke-' + (sync + 1) + ' tidak boleh menghidupkan hangus');
  assert.ok(db.every(r => r.min_cpm === null));
}
// Sentinel mempertahankan est aman tersimpan
assert.strictEqual(guardIngest(db[0], campOnly[0]).est_payout, karomah[0][2]);
// Video normal tetap naik est-nya
const tehPrev = { platform: 'konten.com', status: 'Approved',
  min_cpm: 1000, pay_at_min: 3200, est_payout: 6115 };
assert.strictEqual(guardIngest(tehPrev, { ...tarif, platform: 'konten.com',
  min_cpm: 1000, pay_at_min: 3200, full_cpm: 10000, pay_at_full: 64000,
  views: 33964, est_payout: 6115 }).est_payout,
  Math.floor(33964 * 64000 / 10000));
// Deteksi end_cause terisi ada di scrape.kt v0.1.21 (mirror JS
// di atas masih v0.1.19, tidak mencakupnya).
console.log('ALL PASS v0.1.21 merge syn + guard persisten 2x sinkron');
