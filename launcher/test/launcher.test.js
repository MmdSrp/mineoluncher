'use strict';
const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const path = require('path');
const { install, marker, mavenPath, allowed } = require('../src/core/install');
const { buildArgs, splitArgs, writeActiveProfile, launch } = require('../src/core/launch');
const { Store } = require('../src/core/store');
const auth = require('../src/core/auth');
const { safeJoin, download } = require('../src/core/util');
const { fakeMojang, serve, sha1, tmp } = require('./fake');

test('installs, repairs, and launches a real Java process', async () => {
  const fake = await fakeMojang();
  const root = tmp();
  const gameDir = path.join(root, 'game dir'); // spaces must survive
  const clientJar = path.join(root, 'client.jar');
  fs.writeFileSync(clientJar, 'mod');
  const opts = { gameDir, endpoints: fake.endpoints, clientJar, platform: 'win32' };
  const installed = await install(opts);
  assert.ok(fs.existsSync(path.join(gameDir, 'natives', 'lwjgl.dll')));
  assert.ok(!fs.existsSync(path.join(gameDir, 'natives', 'META-INF')));
  assert.strictEqual(fs.readFileSync(path.join(gameDir, 'mods', '1.8.9', 'mineo-client.jar'), 'utf8'), 'mod');
  assert.strictEqual(installed.classpath.length, 4);

  // second run downloads nothing again; a damaged file is repaired
  await install(opts);
  assert.strictEqual(fake.hits['lib.jar'], 1);
  fs.writeFileSync(path.join(gameDir, 'libraries/com/example/lib/1.0/lib-1.0.jar'), 'corrupt');
  await install(opts);
  assert.strictEqual(fake.hits['lib.jar'], 2);

  writeActiveProfile(gameDir, 'PvP');
  assert.strictEqual(fs.readFileSync(path.join(gameDir, 'config/mineo/active.txt'), 'utf8'), 'PvP\n');

  const settings = { ramMb: 1024, jvmArgs: '-Dx="a b"', gameArgs: '', width: 800, height: 600, fullscreen: true, server: 'host:1234' };
  const args = buildArgs({ installed, settings, account: { name: 'Steve', uuid: 'u', accessToken: 'TOKEN' } });
  assert.ok(args.includes('-Xmx1024M') && args.includes('-Dx=a b'));
  assert.ok(args.some((a) => a.startsWith('-Dlog4j.configurationFile=')));
  let out = '';
  let exit;
  const exited = new Promise((r) => (exit = r));
  await launch({ javaPath: 'java', args, gameDir, onLog: (t) => (out += t), onExit: exit });
  assert.strictEqual(await exited, 0, out);
  await new Promise((r) => setTimeout(r, 100));
  for (const want of ['ARG Steve', `ARG ${gameDir}`, 'ARG --fullscreen', 'ARG host', 'ARG 1234']) assert.ok(out.includes(want), want + '\n' + out);
  fake.close();
});

test('rejects a tampered download', async () => {
  const fake = await fakeMojang();
  fake.files['client.jar'] = Buffer.from('tampered');
  const root = tmp();
  const clientJar = path.join(root, 'c.jar');
  fs.writeFileSync(clientJar, 'mod');
  await assert.rejects(install({ gameDir: path.join(root, 'g'), endpoints: fake.endpoints, clientJar, platform: 'win32' }), /Checksum mismatch/);
  fake.close();
});

test('installs and launches plain Forge when the client jar is missing', async () => {
  const fake = await fakeMojang();
  const gameDir = path.join(tmp(), 'g');
  const installed = await install({ gameDir, endpoints: fake.endpoints, clientJar: '/nope', platform: 'win32' });
  assert.strictEqual(installed.client, false);
  assert.ok(fs.existsSync(marker(gameDir)));
  const settings = { ramMb: 512, jvmArgs: '', gameArgs: '', width: 800, height: 600, fullscreen: false, server: '' };
  let out = '';
  let exit;
  const exited = new Promise((r) => (exit = r));
  await launch({ javaPath: 'java', args: buildArgs({ installed, settings, account: { name: 'Alex', uuid: 'u', accessToken: '0', offline: true } }), gameDir, onLog: (t) => (out += t), onExit: exit });
  assert.strictEqual(await exited, 0, out);
  fake.close();
});

test('falls back to the next mirror and checks every accepted hash', async () => {
  const s = await serve((req, res) => {
    if (req.url === '/bad') return res.end('wrong');
    if (req.url === '/good') return res.end('right');
    res.writeHead(404); res.end();
  });
  const dest = path.join(tmp(), 'x.jar');
  await download({ urls: [s.url + 'gone', s.url + 'bad', s.url + 'good'], sha1: ['0'.repeat(40), sha1(Buffer.from('right'))], dest });
  assert.strictEqual(fs.readFileSync(dest, 'utf8'), 'right');
  s.close();
});

test('helpers', () => {
  assert.deepStrictEqual(splitArgs('-a "-b=c d"  -e'), ['-a', '-b=c d', '-e']);
  assert.strictEqual(mavenPath('a.b:c:1:x'), 'a/b/c/1/c-1-x.jar');
  assert.strictEqual(allowed([{ action: 'allow' }, { action: 'disallow', os: { name: 'osx' } }], 'windows'), true);
  assert.throws(() => safeJoin('/tmp/x', '../y'), /Unsafe/);
});

test('settings persist, are sanitised, and tokens are not stored in clear', () => {
  const dir = tmp();
  const crypt = { encrypt: (t) => Buffer.from(t).toString('base64'), decrypt: (t) => Buffer.from(t, 'base64').toString() };
  const a = new Store(dir, crypt);
  a.update({ ramMb: 99, profile: 'Nope', server: 'bad host!', width: 'x', fullscreen: true });
  a.putAccount({ uuid: '1', name: 'Alex', refreshToken: 'secret-token' });
  const b = new Store(dir, crypt);
  assert.strictEqual(b.settings.ramMb, 512);
  assert.strictEqual(b.settings.profile, 'BedWars');
  assert.strictEqual(b.settings.server, '');
  assert.strictEqual(b.settings.fullscreen, true);
  assert.strictEqual(b.refreshTokenFor('1'), 'secret-token');
  assert.ok(!fs.readFileSync(b.file, 'utf8').includes('secret-token'));
  assert.ok(!JSON.stringify(b.publicState()).includes('token'));
  b.removeAccount('1');
  assert.strictEqual(b.activeAccount, null);
});

test('Microsoft device sign-in chain', async () => {
  let polls = 0;
  let owns = true;
  const s = await serve((req, res) => {
    const reply = (code, body) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(body)); };
    const routes = {
      '/device': () => reply(200, { device_code: 'd', user_code: 'ABCD', interval: 1 }),
      '/token': () => (polls++ ? reply(200, { access_token: 'ms', refresh_token: 'r' }) : reply(400, { error: 'authorization_pending' })),
      '/xbl': () => reply(200, { Token: 'x', DisplayClaims: { xui: [{ uhs: 'h' }] } }),
      '/xsts': () => reply(200, { Token: 'y' }),
      '/mc': () => reply(200, { access_token: 'mc' }),
      '/profile': () => (owns ? reply(200, { id: 'abc', name: 'Steve' }) : reply(404, {})),
    };
    routes[req.url]();
  });
  const endpoints = { msDevice: s.url + 'device', msToken: s.url + 'token', xbl: s.url + 'xbl', xsts: s.url + 'xsts', mcLogin: s.url + 'mc', mcProfile: s.url + 'profile' };
  await assert.rejects(auth.startDeviceCode({ clientId: '', endpoints }), /client\) ID/);
  const device = await auth.startDeviceCode({ clientId: 'c', endpoints });
  const ms = await auth.pollDeviceCode({ clientId: 'c', endpoints, device, sleep: async () => {} });
  assert.deepStrictEqual(await auth.minecraftSession({ endpoints, msAccessToken: ms.access_token }), { accessToken: 'mc', name: 'Steve', uuid: 'abc' });
  owns = false;
  await assert.rejects(auth.minecraftSession({ endpoints, msAccessToken: 'ms' }), /does not own/);
  s.close();
});

test('offline profiles need one verified owner first', () => {
  const dir = tmp();
  const crypt = { encrypt: (t) => t, decrypt: (t) => t };
  const a = new Store(dir, crypt);
  assert.throws(() => a.addOffline('Steve'), /owns Minecraft/);
  a.putAccount({ uuid: '1', name: 'Alex', refreshToken: 'r' });
  a.removeAccount('1');
  const b = new Store(dir, crypt); // the unlock survives restarts
  assert.throws(() => b.addOffline('no spaces!'), /3 to 16/);
  b.addOffline('Steve');
  assert.strictEqual(b.publicState().accounts[0].offline, true);
  assert.strictEqual(b.activeAccount, '5627dd98e6be3c21b8a8e92344183641');
  assert.strictEqual(b.refreshTokenFor(b.activeAccount), null);
});
