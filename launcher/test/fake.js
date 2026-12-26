'use strict';
/** A stand-in for Mojang + Forge, shared by the unit tests and the window test. */
const fs = require('fs');
const os = require('os');
const path = require('path');
const http = require('http');
const zlib = require('zlib');
const crypto = require('crypto');
const { execFileSync } = require('child_process');
const { mavenPath, FORGE_VERSION } = require('../src/core/install');

const sha1 = (b) => crypto.createHash('sha1').update(b).digest('hex');
const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'mineo-'));

function crc32(buf) {
  let c = ~0;
  for (const b of buf) { c ^= b; for (let k = 0; k < 8; k++) c = (c >>> 1) ^ (0xedb88320 & -(c & 1)); }
  return ~c >>> 0;
}
function makeZip(files) {
  const locals = []; const central = []; let offset = 0;
  for (const [name, data] of Object.entries(files)) {
    const n = Buffer.from(name); const z = zlib.deflateRawSync(data);
    const l = Buffer.alloc(30); l.writeUInt32LE(0x04034b50); l.writeUInt16LE(20, 4); l.writeUInt16LE(8, 8);
    l.writeUInt32LE(crc32(data), 14); l.writeUInt32LE(z.length, 18); l.writeUInt32LE(data.length, 22); l.writeUInt16LE(n.length, 26);
    const c = Buffer.alloc(46); c.writeUInt32LE(0x02014b50); c.writeUInt16LE(8, 10); c.writeUInt32LE(crc32(data), 16);
    c.writeUInt32LE(z.length, 20); c.writeUInt32LE(data.length, 24); c.writeUInt16LE(n.length, 28); c.writeUInt32LE(offset, 42);
    locals.push(l, n, z); central.push(c, n); offset += 30 + n.length + z.length;
  }
  const dir = Buffer.concat(central); const e = Buffer.alloc(22); e.writeUInt32LE(0x06054b50);
  e.writeUInt16LE(Object.keys(files).length, 10); e.writeUInt32LE(dir.length, 12); e.writeUInt32LE(offset, 16);
  return Buffer.concat([...locals, dir, e]);
}

async function serve(handler) {
  const server = http.createServer(handler);
  await new Promise((r) => server.listen(0, '127.0.0.1', r));
  return { url: `http://127.0.0.1:${server.address().port}/`, close: () => server.close() };
}

/** A stand-in for Mojang + Forge whose "game" is a tiny real Java program. */
async function fakeMojang() {
  const work = tmp();
  fs.writeFileSync(path.join(work, 'FakeGame.java'), 'public class FakeGame { public static void main(String[] a){ for (String s : a) System.out.println("ARG " + s); System.out.println("LWJGL " + System.getProperty("java.library.path")); } }');
  execFileSync('javac', ['-d', work, path.join(work, 'FakeGame.java')], { stdio: 'ignore' });
  const forgeJar = makeZip({ 'FakeGame.class': fs.readFileSync(path.join(work, 'FakeGame.class')) });
  const files = {};
  const hits = {};
  const s = await serve((req, res) => {
    const key = req.url.slice(1); hits[key] = (hits[key] || 0) + 1;
    if (!(key in files)) { res.writeHead(404); return res.end(); }
    res.end(files[key]);
  });
  const put = (key, data) => { files[key] = Buffer.from(data); return { url: s.url + key, sha1: sha1(files[key]), size: files[key].length }; };
  const native = makeZip({ 'lwjgl.dll': Buffer.from('native'), 'META-INF/MANIFEST.MF': Buffer.from('x') });
  const asset = Buffer.from('a sound');
  put(`res/${sha1(asset).slice(0, 2)}/${sha1(asset)}`, asset);
  const version = {
    downloads: { client: put('client.jar', 'vanilla') },
    assetIndex: { id: '1.8', ...put('index.json', JSON.stringify({ objects: { 'a.ogg': { hash: sha1(asset) } } })) },
    logging: { client: { argument: '-Dlog4j.configurationFile=${path}', file: { id: 'client-1.7.xml', ...put('log.xml', '<x/>') } } },
    libraries: [
      { name: 'com.example:lib:1.0', downloads: { artifact: { path: 'com/example/lib/1.0/lib-1.0.jar', ...put('lib.jar', 'lib') } } },
      { name: 'org.lwjgl:natives:1', natives: { windows: 'natives-windows' }, downloads: { classifiers: { 'natives-windows': { path: 'n/n.jar', ...put('native.jar', native) } } } },
      { name: 'mac:only:1', rules: [{ action: 'allow', os: { name: 'osx' } }], downloads: { artifact: { path: 'mac.jar', url: s.url + 'missing', sha1: 'x' } } },
    ],
  };
  const v = put('1.8.9.json', JSON.stringify(version));
  put('manifest.json', JSON.stringify({ versions: [{ id: '1.8.9', ...v }] }));
  const installer = makeZip({
    'install_profile.json': Buffer.from(JSON.stringify({
      install: { path: `net.minecraftforge:forge:${FORGE_VERSION}`, filePath: 'universal.jar' },
      versionInfo: {
        id: '1.8.9-forge', mainClass: 'FakeGame',
        minecraftArguments: '--username ${auth_player_name} --gameDir ${game_directory} --accessToken ${auth_access_token} --tweakClass T',
        libraries: [{ name: `net.minecraftforge:forge:${FORGE_VERSION}`, url: 'x' }, { name: 'a.b:extra:2', url: 'x' }, { name: 'srv:only:1', clientreq: false }],
      },
    })),
    'universal.jar': forgeJar,
  });
  const base = `maven/net/minecraftforge/forge/${FORGE_VERSION}/forge-${FORGE_VERSION}-installer.jar`;
  put(base, installer); put(base + '.sha1', sha1(installer));
  put('maven/' + mavenPath('a.b:extra:2'), 'extra');
  const endpoints = { manifest: s.url + 'manifest.json', resources: s.url + 'res/', libraries: s.url + 'libs/', forgeMaven: s.url + 'maven/' };
  return { endpoints, hits, files, close: s.close, work };
}

module.exports = { fakeMojang, serve, sha1, tmp, makeZip };
