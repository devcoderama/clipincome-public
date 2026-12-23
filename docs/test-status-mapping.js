// Mirror mapping status scrape.kt (API + DOM) — bug 23 Des 2026:
// konten.com Pending 3, aplikasi 8 karena 5 Need Action ikut Pending.
const assert = require('assert');
function mapApi(blob, isClaimed) {
  const has = (...w) => w.some(x => blob.toLowerCase().includes(x));
  if (has('need_action','need action','reject','tolak','tidak lolos',
      'ditinjau','banding','appeal','menunggu review','menunggu diproses',
      'menunggu_review','menunggu_diproses')) return 'Rejected';
  if (has('campaign selesai','campaign_selesai','campaign ended',
      'campaign_ended')) return 'Campaign Selesai';
  if (has('approv','setujui')) return 'Approved';
  if (has('paid','bayar') || isClaimed) return 'Paid';
  if (has('pending','menunggu','in review','in_review')) return 'Pending';
  return 'Tidak Diketahui';
}
function mapDom(joined) {
  const m = joined.match(/(Need\s*Action|Ditinjau|Campaign\s*Selesai|Tidak\s*Lolos|Menunggu\s*(?:Review|Diproses)|Approved|Disetujui|Pending|Menunggu|In Review|Rejected|Ditolak|Paid|Dibayar)/i);
  const status = m ? m[1] : '';
  if (/need\s*action|ditinjau|tidak\s*lolos|ditolak|rejected|menunggu\s*(review|diproses)/i.test(joined)) return 'Rejected';
  if (/campaign\s*selesai/i.test(joined)) return 'Campaign Selesai';
  if (/dibayar|paid/i.test(status)) return 'Paid';
  if (/disetujui|approved/i.test(status)) return 'Approved';
  if (/pending|menunggu|in review/i.test(status)) return 'Pending';
  return 'Tidak Diketahui';
}
// Komposisi nyata 23 Des 2026: 68 kartu.
const cards = [
  ...Array(55).fill('approved'),
  ...Array(3).fill('pending_review'),
  'rejected', 'rejected', 'rejected',           // 3 Jules lama
  'menunggu review', 'ditinjau',                  // Keren/Gaspol banding
  ...Array(5).fill('campaign selesai'),
];
assert.strictEqual(cards.length, 68);
const mapped = cards.map(c => mapApi(c));
assert.strictEqual(mapped.filter(s => s === 'Approved').length, 55);
assert.strictEqual(mapped.filter(s => s === 'Pending').length, 3);
assert.strictEqual(mapped.filter(s => s === 'Rejected').length, 5);
assert.strictEqual(mapped.filter(s => s === 'Campaign Selesai').length, 5);
// Blob gabungan: banding menang atas pending/approved semu.
assert.strictEqual(mapApi('pending_review | menunggu review'), 'Rejected');
assert.strictEqual(mapApi('need_action'), 'Rejected');
assert.strictEqual(mapApi(''), 'Tidak Diketahui');
assert.strictEqual(mapApi('pending'), 'Pending'); // Ternak metrics_status
// DOM kartu analitik.
assert.strictEqual(mapDom('Jules @klippecahofficial Views 1.162 Direview Maks 1 hari kerja lagi Pending'), 'Pending');
assert.strictEqual(mapDom('Need Action Menunggu Review #9f711c37'), 'Rejected');
assert.strictEqual(mapDom('Campaign Selesai Budget Habis'), 'Campaign Selesai');
assert.strictEqual(mapDom('Approved Est Payout Rp5.160'), 'Approved');
assert.strictEqual(mapDom('tanpa status'), 'Tidak Diketahui');
console.log('ALL PASS status mapping 55/3/5/5 -> pending=3');
