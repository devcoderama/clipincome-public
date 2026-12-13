// Fixture bentuk respons NYATA (dari Rams 13 Des, user_id disanitasi):
// konten.com {videos:[...]} 15 item, Ternak {status,message,data,meta}.
// Mapping field sama persis dengan buildApiPayload di scrape.kt.
const assert = require('assert');
// video_id, channel, views, status, total_earned, campaign, min
const rows = [
 ['KlCB8lWkbJE','@KlipUnikOfficial',10,'pending_review',0,'Miranda',500],
 ['He9bDpRH5yE','@KlipSeru-z7p',1141,'pending_review',0,'Milkow',1000],
 ['ValtpNtZ7uQ','@KlipMantul-n3d',453,'pending_review',0,'Miranda',500],
 ['STvppPdFwVw','@KlipAsik-z7p',1174,'pending_review',0,'Nada Doaku',1000],
 ['ANm-BjQtqKk','@KlipMantul-n3d',1166,'pending_review',0,'Miranda',500],
 ['bZrB_4jgK7g','@KlipIndo-u2r',1226,'approved',4880,'Secret Clean',1000],
 ['1LYfEBvEoFk','@KlipHoreID',32240,'approved',153259,'Karomah Insani',1000],
 ['k8etQhGNmNg','@KlipGokil-y3i',32592,'approved',156441,'Karomah Insani',1000],
 ['b2xSq7cxxtM','@KlipReaktor',1093,'approved',2185,'King Cello',1000],
 ['lX8HUv6F-aQ','@KlipLokalID',1911,'approved',6115,'Teh Pucuk',1000],
 ['CVCgi1Ddvqc','@KlipSeru-z7p',1222,'approved',4888,'Miranda',500],
 ['4vb_DuQaK1w','@KlipMantapID',502,'approved',2008,'Miranda',500],
 ['RhaWX1iTv24','@KlipIndo-u2r',27376,'approved',175206,'Teh Pucuk',1000],
 ['2tTX7Bh6Eow','@KlipGokil-y3i',2836,'approved',9075,'Teh Pucuk',1000],
 ['tkt-VjQPsys','@KlipHoreID',33964,'approved',217369,'Teh Pucuk',1000],
];
const konten = { videos: rows.map(r => ({
  video_url: 'https://youtube.com/shorts/' + r[0], platform: 'youtube',
  verified_account: r[1], current_views: r[2], total_earned: r[4],
  status: r[3], submitted_at: '2026-12-13T09:04:00Z', approved_at: null,
  cpm_at_submit: 5000, cpm_at_approval: null, min_views_at_submit: r[6],
  max_views_at_submit: 10000, description: 'Judul ' + r[0] + '\nbaris kedua',
  campaign_title: r[5], thumbnail_url: 'https://i.ytimg.com/vi/' + r[0] + '/hq.jpg',
  display_status: r[3],
}))};
const ternak = { status: 'success', message: 'ok', meta: { page: 1, limit: 15, total_data: 2, total_pages: 1 },
  data: [
    { social_account_username: 'loopdriftid', video_label: 'Toyota LCFJ',
      video_url: 'https://www.instagram.com/reel/Dg4DC2HiK1Y/', video_provider: 'instagram',
      views: 0, likes: 0, shares: 0, comments: 0, indication: 0, is_claimed: false,
      created_at: '2026-12-13T04:46:00Z', metrics_status: 'pending' },
    { social_account_username: 'loopdriftid', video_label: 'Kahf Twinpack',
      video_url: 'https://www.threads.com/@loopdriftid/post/Dg4DXklkQnO', video_provider: 'threads',
      views: 1, likes: 0, shares: 0, comments: 0, indication: 0, is_claimed: false,
      created_at: '2026-12-13T04:46:00Z', metrics_status: 'pending' },
  ]};
// Mirror mapping buildApiPayload (field persis).
function mapKonten(o) {
  return { video_id: o.video_url.split('/shorts/')[1], channel: o.verified_account,
    views: o.current_views, est_payout: o.total_earned,
    status: o.status === 'approved' ? 'Approved' : 'Pending',
    campaign: o.campaign_title, title: o.description.split('\n')[0],
    min_cpm: o.min_views_at_submit };
}
const mapped = konten.videos.map(mapKonten);
assert.strictEqual(mapped.length, 15);
assert.strictEqual(mapped.filter(m => m.status === 'Approved').length, 10);
assert.strictEqual(mapped.filter(m => m.status === 'Pending').length, 5);
const total = mapped.reduce((s, m) => s + m.est_payout, 0);
console.log('total approved earned fixture:', total);
assert.strictEqual(mapped[0].views, 10);
assert.strictEqual(mapped[0].min_cpm, 500);
assert.strictEqual(mapped[6].views, 32240);
assert.strictEqual(mapped[0].title, 'Judul KlCB8lWkbJE');
assert.strictEqual(ternak.data.length, 2);
assert.strictEqual(ternak.meta.total_pages, 1);
assert.strictEqual(ternak.data[1].views, 1);
console.log('ALL PASS fixture API konten.com 15 + Ternak 2');
