// Tes parser SCRAPE_JS (diambil persis dari scrape.kt) di Chromium lokal
// terhadap fixture kartu analitik konten.com berisi 15 kartu nilai nyata
// sinkron 13 Des 17:43 WIB. Struktur HTML generik (tanpa class khusus)
// karena parser memang tidak boleh bergantung class situs.
const fs = require('fs');
const { chromium } = require(process.env.HOME + '/workspace/tools/playwright-check/node_modules/playwright-core');

const kt = fs.readFileSync(process.env.HOME +
  '/workspace/clipincome-public/android/app/src/main/java/com/devcoderama/clipincome/scrape.kt', 'utf8');
const js = kt.split('const val SCRAPE_JS = """')[1].split('"""')[0].split("${'$'}").join('$');

// video_id, campaign, channel, views tampil, status, est payout tampil
const cards = [
  ['KlCB8lWkbJE','Miranda','@KlipUnikOfficial','10','Pending',null],
  ['He9bDpRH5yE','Milkow','@KlipSeru-z7p','1.141','Pending',null],
  ['ValtpNtZ7uQ','Miranda','@KlipMantul-n3d','453','Pending',null],
  ['STvppPdFwVw','Nada Doaku','@KlipAsik-z7p','1.174','Pending',null],
  ['ANm-BjQtqKk','Miranda','@KlipMantul-n3d','1.166','Pending',null],
  ['bZrB_4jgK7g','Secret Clean','@KlipIndo-u2r','1.226','Approved','Rp4.880'],
  ['1LYfEBvEoFk','Karomah Insani','@KlipHoreID','32.240','Approved','Rp154.752'],
  ['k8etQhGNmNg','Karomah Insani','@KlipGokil-y3i','32.592','Approved','Rp156.441'],
  ['b2xSq7cxxtM','King Cello','@KlipReaktor','1.093','Approved','Rp2.185'],
  ['lX8HUv6F-aQ','Teh Pucuk','@KlipLokalID','1.911','Approved','Rp6.115'],
  ['CVCgi1Ddvqc','Miranda','@KlipSeru-z7p','1.222','Approved','Rp4.888'],
  ['4vb_DuQaK1w','Miranda','@KlipMantapID','502','Approved','Rp2.008'],
  ['RhaWX1iTv24','Teh Pucuk','@KlipIndo-u2r','27.376','Approved','Rp175.206'],
  ['2tTX7Bh6Eow','Teh Pucuk','@KlipGokil-y3i','2.836','Approved','Rp9.075'],
  ['tkt-VjQPsys','Teh Pucuk','@KlipHoreID','33.964','Approved','Rp217.369'],
];
const html = `<html><body>
<div><div>Bisa Dicairkan</div><div>Rp225.072</div>
<div>Sedang Diproses</div><div>Rp500.866</div><button>Withdraw</button></div>
${cards.map(c => `<div><a href="https://youtube.com/shorts/${c[0]}"><img></a>
<div>${c[1]}</div><div>${c[2]}</div><div>${c[3]} views</div>
<div>${c[4]}</div>${c[5] ? `<div>${c[5]}</div>` : ''}</div>`).join('\n')}
</body></html>`;


// Varian B: kartu TANPA anchor video (thumbnail ytimg + data-video-id +
// status Indonesia) — bentuk DOM nyata yang mungkin, penyebab 0 kartu.
const variantB = `<html><body><div>${cards.map(c => `
<div class="card"><img src="https://i.ytimg.com/vi/${c[0]}/hqdefault.jpg">
<div>${c[1]}</div><div>${c[2]}</div><div>${c[3]} views</div>
<div>${c[4] === 'Approved' ? 'Disetujui' : 'Menunggu Review'}</div>
${c[5] ? `<div>Estimasi ${c[5]}</div>` : ''}</div>`).join('')}</div></body></html>`;

const whopHtml = `<html><body><div>Balance $12.34</div>
<div><a href="https://youtube.com/shorts/abc123XYZ09">v</a>
<div>Mumford &amp; Sons</div><div>@ClipRushClips-f7y</div>
<div>1,500 views</div><div>Pending</div><div>$3.00</div></div></body></html>`;

const ternakHtml = `<html><body><div>Saldo Rp0</div>
<div><a href="https://youtube.com/shorts/PU1RVLs9znI">v</a>
<div>Idol Meta</div><div>@KlipHeboh-f8q</div>
<div>161 views</div><div>Pending</div></div>
<div><a href="https://www.instagram.com/reel/Dg4DC2HiK1Y/">v</a>
<div>TOYOTA LCFJ</div><div>@loopdriftid</div>
<div>137 views</div><div>Menunggu</div></div></body></html>`;

(async () => {
  const browser = await chromium.launch({ args: ['--no-sandbox'] });
  const page = await browser.newPage();
  let fail = 0;
  const check = (name, cond, extra) => {
    console.log((cond ? 'PASS' : 'FAIL') + ' ' + name + (extra ? ' ' + extra : ''));
    if (!cond) fail++;
  };

  await page.setContent(html);
  const out = JSON.parse(await page.evaluate(`(${js})('konten.com')`));
  check('konten kartu=15', out.reports.length === 15, 'dapat ' + out.reports.length);
  check('konten approved=10', out.reports.filter(r => r.status === 'Approved').length === 10);
  check('konten pending=5', out.reports.filter(r => r.status === 'Pending').length === 5);
  const total = out.reports.reduce((s, r) => s + (r.est_payout || 0), 0);
  check('konten total payout=732919', total === 732919, 'dapat ' + total);
  const views = Object.fromEntries(out.reports.map(r => [r.video_id, r.views]));
  check('views Karomah 32240', views['1LYfEBvEoFk'] === 32240, '' + views['1LYfEBvEoFk']);
  check('views KlipUnik 10', views['KlCB8lWkbJE'] === 10);
  check('payout bisa=225072', out.payout && out.payout.bisa_dicairkan === 225072,
    JSON.stringify(out.payout));
  check('payout proses=500866', out.payout && out.payout.sedang_diproses === 500866);
  check('campaign terbaca', out.reports.every(r => r.campaign));
  check('channel terbaca', out.reports.every(r => r.channel && r.channel.startsWith('@')));


  await page.setContent(variantB);
  const b = JSON.parse(await page.evaluate(`(${js})('konten.com')`));
  check('varianB kartu=15', b.reports.length === 15, 'dapat ' + b.reports.length);
  check('varianB approved=10', b.reports.filter(r => r.status === 'Approved').length === 10);
  const btotal = b.reports.reduce((s2, r) => s2 + (r.est_payout || 0), 0);
  check('varianB total payout=732919', btotal === 732919, 'dapat ' + btotal);
  check('varianB debug ada', !!(b.debug && b.debug.text_length > 0), JSON.stringify(b.debug));

  // Varian C: DOM nyata HP Rams v0.1.5 — kartu berstatus TANPA tautan
  // video dan TANPA id di atribut/thumbnail (61 elemen berstatus,
  // 0 tautan). Parser harus tetap menghasilkan 15 report id sintetis.
  const variantC = `<html><body><div>${cards.map(c => `
  <div><div><span>${c[1]}</span><span>${c[4]}</span></div>
  <div>${c[2]}</div><div>${c[3]} views</div>
  ${c[5] ? `<div>Estimasi payout ${c[5]}</div>` : '<div>Estimasi payout Rp-</div>'}
  <div>Min views 500</div></div>`).join('')}</div></body></html>`;
  await page.setContent(variantC);
  const cOut = JSON.parse(await page.evaluate(`(${js})('konten.com')`));
  check('varianC kartu=15', cOut.reports.length === 15, 'dapat ' + cOut.reports.length);
  check('varianC id sintetis unik',
    new Set(cOut.reports.map(r => r.video_id)).size === 15 &&
    cOut.reports.every(r => r.video_id.startsWith('syn_')));
  check('varianC approved=10',
    cOut.reports.filter(r => r.status === 'Approved').length === 10);

  await page.setContent(whopHtml);
  const w = JSON.parse(await page.evaluate(`(${js})('Whop')`));
  check('whop kartu=1 views=1500', w.reports.length === 1 && w.reports[0].views === 1500,
    JSON.stringify(w.reports));
  check('whop balance=12', w.balance === 12, '' + w.balance);

  await page.setContent(ternakHtml);
  const t = JSON.parse(await page.evaluate(`(${js})('Ternak Klip')`));
  check('ternak kartu=2', t.reports.length === 2, JSON.stringify(t.reports.map(r => r.video_id)));
  check('ternak status Menunggu->Pending', t.reports[1] && t.reports[1].status === 'Pending');

  await browser.close();
  console.log(fail === 0 ? 'ALL PASS' : fail + ' FAIL');
  process.exit(fail ? 1 : 0);
})();
