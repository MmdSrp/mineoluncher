'use strict';
// End to end: real PHP server, fake bank. Run: node website/test/run.js
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { spawn } = require('child_process');

async function startSite() {
  const root = path.join(__dirname, '..');
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'mineo-site-'));
  const port = 20000 + Math.floor(Math.random() * 20000);
  const gw = `http://127.0.0.1:${port + 1}`;
  const base = `http://127.0.0.1:${port}`;
  const cfg = fs.readFileSync(path.join(root, 'config.sample.php'), 'utf8')
    .replace("'https://example.com'", `'${base}'`)
    .replace("__DIR__ . '/data/mineo.sqlite'", `'${dir}/db.sqlite'`)
    .replace("'gateway_api' => '', 'gateway_pay' => '', 'session_server' => ''", `'gateway_api' => '${gw}', 'gateway_pay' => '${gw}', 'session_server' => '${gw}'`);
  fs.writeFileSync(path.join(dir, 'config.php'), cfg);
  const env = { ...process.env, MINEO_CONFIG: path.join(dir, 'config.php') };
  const procs = [
    spawn('php', ['-S', `127.0.0.1:${port}`, '-t', path.join(root, 'public')], { env, stdio: 'ignore' }),
    spawn('php', ['-S', `127.0.0.1:${port + 1}`, path.join(__dirname, 'fake_gateway.php')], { env, stdio: 'ignore' }),
  ];
  for (let i = 0; i < 50; i++) {
    try { await fetch(base + '/assets/style.css'); await fetch(gw); break; } catch (e) { await new Promise((r) => setTimeout(r, 100)); }
  }
  return { base, gw, close: () => procs.forEach((p) => p.kill()) };
}
module.exports = { startSite };

async function main() {
  const site = await startSite();
  try {
    const jar = {};
    const web = async (url, form) => {
      const res = await fetch(site.base + url, {
        method: form ? 'POST' : 'GET', redirect: 'manual', body: form && new URLSearchParams(form),
        headers: { cookie: Object.entries(jar).map(([k, v]) => `${k}=${v}`).join('; ') },
      });
      for (const c of res.headers.getSetCookie()) { const [k, v] = c.split(';')[0].split('='); jar[k] = v; }
      return { status: res.status, location: res.headers.get('location'), text: await res.text() };
    };
    const csrfOf = (t) => /name="csrf" value="([^"]+)"/.exec(t)[1];
    let csrf = csrfOf((await web('/index.php')).text);
    assert.match((await web('/index.php', { do: 'register', username: 'ali', password: 'password1' })).text, /تازه کن/); // no CSRF token
    assert.strictEqual((await web('/index.php', { do: 'register', username: 'ali', password: 'password1', csrf })).status, 302);
    assert.match((await web('/index.php')).text, /کیپ‌ها/);

    const api = async (what, body = {}, token) => {
      const res = await fetch(`${site.base}/api.php?do=${what}`, { method: 'POST', body: JSON.stringify(body), headers: token ? { 'X-Auth-Token': token } : {} });
      return { status: res.status, ...(await res.json()) };
    };
    assert.strictEqual((await api('login', { username: 'ali', password: 'wrong-pass' })).status, 400);
    const { token } = await api('login', { username: 'ali', password: 'password1' });
    assert.ok(token);
    assert.strictEqual((await api('me', {}, 'nope')).status, 401);
    const item = async (id) => (await api('me', {}, token)).items.find((c) => c.id === id);
    assert.strictEqual((await item('sakura')).owned, false);
    assert.strictEqual((await item('aurora')).owned, true); // free
    assert.strictEqual((await api('equip', { item: 'sakura' }, token)).status, 400);

    // buy: nothing is granted until the bank confirms
    const { url } = await api('buy', { item: 'sakura' }, token);
    const authority = url.split('/').pop();
    const callback = (status) => web(`/callback.php?Authority=${authority}&Status=${status}`);
    assert.match((await callback('OK')).text, /ناموفق/); // forged "OK" before paying
    assert.strictEqual((await item('sakura')).owned, false);
    assert.match((await callback('NOK')).text, /انجام نشد/);
    await fetch(url); // pay at the fake bank
    assert.match((await callback('OK')).text, /خرید موفق/);
    assert.match((await callback('OK')).text, /خرید موفق/); // reload is harmless
    assert.strictEqual((await item('sakura')).owned, true);
    assert.strictEqual((await api('buy', { item: 'sakura' }, token)).status, 400);
    await api('equip', { item: 'sakura' }, token);

    // others see the cape only after Mojang confirms the player
    const cape = () => fetch(`${site.base}/api.php?do=cape&name=MmdSrp`);
    assert.strictEqual((await cape()).status, 404);
    assert.strictEqual((await api('link', { username: 'Impostor', serverId: 'a'.repeat(40) }, token)).status, 400);
    assert.strictEqual((await api('link', { username: 'MmdSrp', serverId: 'a'.repeat(40) }, token)).minecraft, 'MmdSrp');
    assert.strictEqual((await cape()).headers.get('content-type'), 'image/png');
    console.log('website test passed');
  } finally {
    site.close();
  }
}
if (require.main === module) main().catch((e) => { console.error(e); process.exit(1); });
