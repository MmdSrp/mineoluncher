'use strict';
const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const shop = require('../src/core/shop');
const { Store } = require('../src/core/store');
const { tmp, serve } = require('./fake');

const php = (() => {
  try { const m = execFileSync('php', ['-m']).toString(); return /pdo_sqlite/i.test(m) && /curl/i.test(m); } catch (e) { return false; }
})();

test('only secure store addresses are accepted', () => {
  assert.strictEqual(shop.normalizeSite('https://example.com/mineo/'), 'https://example.com/mineo');
  assert.strictEqual(shop.normalizeSite('http://example.com'), '');
  assert.strictEqual(shop.normalizeSite('file:///etc/passwd'), '');
});

test('buys a cape on the real PHP store and hands it to the mod', { skip: !php && 'PHP is not installed' }, async () => {
  const { startSite } = require('../../website/test/run');
  const site = await startSite();
  try {
    await fetch(site.base + '/index.php').then(async (res) => {
      const csrf = /name="csrf" value="([^"]+)"/.exec(await res.text())[1];
      await fetch(site.base + '/index.php', { method: 'POST', redirect: 'manual', headers: { cookie: res.headers.getSetCookie()[0].split(';')[0] }, body: new URLSearchParams({ do: 'register', username: 'mmd', password: 'password1', csrf }) });
    });
    const { token } = await shop.api(site.base, 'login', { username: 'mmd', password: 'password1' });
    await assert.rejects(shop.api(site.base, 'me', {}, 'bad'), (e) => e.code === 'auth');
    const { url } = await shop.api(site.base, 'buy', { item: 'ember' }, token);
    await fetch(url);
    await fetch(`${site.base}/callback.php?Authority=${url.split('/').pop()}&Status=OK`);
    await shop.api(site.base, 'equip', { item: 'ember' }, token);

    const mojang = await serve((req, res) => { res.writeHead(204); res.end(); });
    const me = await shop.linkMinecraft({ site: site.base, token, sessionServer: mojang.url.replace(/\/$/, ''), session: { name: 'MmdSrp', uuid: 'a'.repeat(32), accessToken: 't' } });
    assert.strictEqual(me.minecraft, 'MmdSrp');
    mojang.close();

    const gameDir = tmp();
    shop.writeCosmetics(gameDir, site.base, await shop.capeImage(site.base, 'ember'));
    assert.ok(fs.existsSync(path.join(gameDir, 'config', 'mineo', 'cape.png')));
    shop.writeCosmetics(gameDir, site.base, null);
    assert.ok(!fs.existsSync(path.join(gameDir, 'config', 'mineo', 'cape.png')));

    const store = new Store(tmp(), { encrypt: (t) => 'x' + t, decrypt: (t) => t.slice(1) });
    store.update({ siteUrl: site.base });
    store.setShop(site.base, 'mmd', token);
    assert.strictEqual(store.shopSession().token, token);
    store.update({ siteUrl: 'https://elsewhere.example' });
    assert.strictEqual(store.shopSession(), null, 'the token never goes to another address');
  } finally {
    site.close();
  }
});
