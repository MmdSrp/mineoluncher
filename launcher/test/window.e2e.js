'use strict';
/**
 * Drives the real Electron window: setup wizard, Install, Launch, language and window buttons.
 * Mojang/Forge are replaced by the local stand-in and "Minecraft" is a tiny Java program.
 * Run: xvfb-run -a node test/window.e2e.js [screenshot-dir]
 */
const assert = require('node:assert');
const fs = require('fs');
const path = require('path');
const { _electron } = require('playwright');
const { fakeMojang, tmp } = require('./fake');
const { offlineUuid } = require('../src/core/store');

(async () => {
  const shots = process.argv[2];
  const fake = await fakeMojang();
  const data = tmp();
  // A wrapper that reports Java 8 (the only version Forge accepts) and runs the machine's Java.
  const java = path.join(data, 'java8');
  fs.writeFileSync(java, '#!/bin/sh\nif [ "$1" = "-version" ]; then echo \'openjdk version "1.8.0_test"\' >&2; exit 0; fi\nexec java "$@"\n', { mode: 0o755 });
  const uuid = offlineUuid('MmdSrp');
  fs.writeFileSync(path.join(data, 'mineo.json'), JSON.stringify({ settings: { javaPath: java, lang: 'fa' } }));

  const start = async () => {
    const app = await _electron.launch({ executablePath: require('electron'), args: ['.', '--no-sandbox', `--user-data-dir=${data}`], cwd: path.join(__dirname, '..') });
    await app.evaluate((_e, endpoints) => {
      const load = process.mainModule.require.bind(process.mainModule);
      Object.assign(load(endpoints.module), { central: '', news: endpoints.manifest }, endpoints);
    }, { ...fake.endpoints, module: path.join(__dirname, '..', 'src', 'core', 'endpoints.js') });
    const page = await app.firstWindow();
    const errors = [];
    page.on('pageerror', (e) => errors.push(e.message));
    page.on('console', (m) => m.type() === 'error' && errors.push(m.text()));
    await page.waitForSelector('#profiles button');
    return { app, page, errors };
  };
  const shot = async (page, name) => { if (shots) { await page.waitForTimeout(450); await page.screenshot({ path: path.join(shots, name + '.png') }); } };

  let { app, page, errors } = await start();
  await page.waitForSelector('#wizard:not(.hidden)');
  await shot(page, 'wizard-1');
  await page.click('#w-next');
  await shot(page, 'wizard-2');
  await page.click('#w-next');
  await page.click('#w-install');
  await page.waitForSelector('#w-done:not(.hidden)', { timeout: 60000 });
  await shot(page, 'wizard-3');
  assert.ok(fs.existsSync(path.join(data, 'game', 'cache', 'installed.json')), 'installed');
  await page.click('#w-next');
  await page.waitForSelector('#wizard', { state: 'hidden' });
  assert.deepStrictEqual(errors, []);
  await app.close();

  // Second start: an account that an owner could have added (test profile only).
  const saved = JSON.parse(fs.readFileSync(path.join(data, 'mineo.json')));
  assert.strictEqual(saved.settings.setupDone, true);
  fs.writeFileSync(path.join(data, 'mineo.json'), JSON.stringify({ ...saved, ownerVerified: true, activeAccount: uuid, accounts: [{ uuid, name: 'MmdSrp', offline: true }] }));
  ({ app, page, errors } = await start());
  assert.ok(await page.isHidden('#wizard'), 'setup is shown once');
  await page.waitForTimeout(300);
  await shot(page, 'home-fa');
  await page.click('#play');
  await page.click('nav [data-page=install]');
  await page.waitForFunction(() => /code 0/.test(document.querySelector('#log').textContent), null, { timeout: 60000 });
  const log = await page.textContent('#log');
  assert.match(log, /ARG MmdSrp/);
  assert.match(log, /plain Forge/);
  await shot(page, 'game-fa');
  for (const name of ['accounts', 'settings', 'guide']) { await page.click(`nav [data-page=${name}]`); await shot(page, name + '-fa'); }
  await page.click('#titlebar [data-lang-set=en]');
  await page.waitForFunction(() => document.documentElement.dir === 'ltr');
  await page.click('nav [data-page=play]');
  assert.strictEqual(await page.textContent('#play span'), 'Launch Game');
  await shot(page, 'home-en');
  await page.click('nav [data-page=settings]');
  await page.click('[data-wall="2"]');
  await page.click('nav [data-page=play]');
  await shot(page, 'home-wall2');
  // The store: real PHP site, fake bank, browser opening captured.
  const { startSite } = require('../../website/test/run');
  const site = await startSite();
  const res = await fetch(site.base + '/index.php');
  const csrf = /name="csrf" value="([^"]+)"/.exec(await res.text())[1];
  await fetch(site.base + '/index.php', { method: 'POST', redirect: 'manual', headers: { cookie: res.headers.getSetCookie()[0].split(';')[0] }, body: new URLSearchParams({ do: 'register', username: 'mmd', password: 'password1', csrf }) });
  // This Linux box has no keyring; Windows provides the real encryption.
  await app.evaluate(({ shell, safeStorage }) => {
    shell.openExternal = async (u) => { global.opened = u; };
    Object.assign(safeStorage, { isEncryptionAvailable: () => true, encryptString: (t) => Buffer.from(t), decryptString: (b) => b.toString() });
  });
  await page.click('#titlebar [data-lang-set=fa]');
  await page.click('nav [data-page=shop]');
  await page.fill('#shop-site input', site.base);
  await page.press('#shop-site input', 'Tab');
  await page.waitForSelector('#shop-login:not(.hidden)');
  await page.fill('#shop-user', 'mmd');
  await page.fill('#shop-pass', 'password1');
  await page.click('#shop-login .btn.primary');
  await page.waitForSelector('[data-cape=sakura]');
  await page.click('[data-cape=sakura]');
  await page.waitForSelector('#toast.show.good');
  const bank = await app.evaluate(() => global.opened);
  await fetch(bank); // pay
  await fetch(`${site.base}/callback.php?Authority=${bank.split('/').pop()}&Status=OK`);
  await page.waitForFunction(() => document.querySelector('#toast').textContent.includes('خرید موفق'), null, { timeout: 20000 });
  await page.click('[data-cape=sakura]'); // wear
  await page.waitForSelector('.cape-card.active [data-cape=sakura]');
  await shot(page, 'shop-fa');
  await page.click('nav [data-page=play]');
  await page.click('#play');
  await page.waitForFunction(() => !document.querySelector('#play').disabled, null, { timeout: 60000 });
  await page.waitForTimeout(1000);
  assert.ok(fs.existsSync(path.join(data, 'game', 'config', 'mineo', 'cape.png')), 'cape handed to the game');
  site.close();
  await page.click('#titlebar [data-lang-set=en]');

  const size = await app.evaluate(({ BrowserWindow }) => { const w = BrowserWindow.getAllWindows()[0]; w.setSize(940, 620); return w.getSize(); });
  await shot(page, 'home-small');
  assert.deepStrictEqual(size, [940, 620]);
  assert.deepStrictEqual(errors, []);
  const closed = app.waitForEvent('close');
  await page.click('[data-win=close]').catch(() => {});
  await closed;
  fake.close();
  console.log('window test passed');
  process.exit(0);
})().catch((e) => { console.error(e); process.exit(1); });
