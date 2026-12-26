'use strict';
const fs = require('fs');
const path = require('path');
const { safeJoin, getJson, download, downloadAll } = require('./util');
const { readZip } = require('./zip');

const MC_VERSION = '1.8.9';
const FORGE_VERSION = '1.8.9-11.15.1.2318-1.8.9';
const CLIENT_JAR = 'mineo-client.jar';

const OS_NAME = { win32: 'windows', darwin: 'osx', linux: 'linux' };

function allowed(rules, os) {
  if (!rules) return true;
  let ok = false;
  for (const r of rules) {
    if (!r.os || r.os.name === os) ok = r.action === 'allow';
  }
  return ok;
}

/** "group:artifact:version[:classifier]" -> maven repository path. */
function mavenPath(name) {
  const [group, artifact, version, classifier] = name.split(':');
  const file = `${artifact}-${version}${classifier ? '-' + classifier : ''}.jar`;
  return `${group.replace(/\./g, '/')}/${artifact}/${version}/${file}`;
}

const libKey = (name) => { const p = name.split(':'); return `${p[0]}:${p[1]}:${p[3] || ''}`; };

/** Written after a complete install, so the launcher knows the game is ready. */
const marker = (gameDir) => path.join(gameDir, 'cache', 'installed.json');

async function installForge(dirs, ep, onProgress) {
  const installer = path.join(dirs.cache, `forge-${FORGE_VERSION}-installer.jar`);
  const url = `${ep.forgeMaven}net/minecraftforge/forge/${FORGE_VERSION}/forge-${FORGE_VERSION}-installer.jar`;
  let sha1;
  if (fs.existsSync(installer + '.sha1')) sha1 = fs.readFileSync(installer + '.sha1', 'utf8'); // lets repeat launches work offline
  else {
    const shaRes = await fetch(url + '.sha1').catch(() => null);
    if (!shaRes || !shaRes.ok) throw new Error('Could not get the Forge checksum from ' + new URL(url).host);
    sha1 = (await shaRes.text()).trim();
  }
  onProgress({ label: 'Downloading Forge', done: 0, total: 1 });
  await download({ url, dest: installer, sha1 });
  fs.writeFileSync(installer + '.sha1', sha1);
  const zip = readZip(fs.readFileSync(installer));
  if (!zip.has('install_profile.json')) throw new Error('Forge installer has no install_profile.json');
  const profile = JSON.parse(zip.get('install_profile.json')().toString());
  const forgeJar = safeJoin(dirs.libraries, mavenPath(profile.install.path));
  fs.mkdirSync(path.dirname(forgeJar), { recursive: true });
  fs.writeFileSync(forgeJar, zip.get(profile.install.filePath)());
  return { info: profile.versionInfo, forgeName: profile.install.path, forgeJar };
}

/**
 * Install vanilla 1.8.9 + Forge + the Mineo client into gameDir.
 * Returns everything needed to build the launch command.
 */
async function install({ gameDir, endpoints: ep, clientJar, platform = process.platform, onProgress = () => {} }) {
  const os = OS_NAME[platform] || 'linux';
  const dirs = {
    game: gameDir,
    cache: path.join(gameDir, 'cache'),
    libraries: path.join(gameDir, 'libraries'),
    assets: path.join(gameDir, 'assets'),
    natives: path.join(gameDir, 'natives'),
    mods: path.join(gameDir, 'mods', MC_VERSION),
  };
  for (const d of Object.values(dirs)) fs.mkdirSync(d, { recursive: true });
  // Without the client jar the game still installs and runs as plain Forge 1.8.9.
  const hasClient = !!clientJar && fs.existsSync(clientJar);

  onProgress({ label: 'Reading version data', done: 0, total: 1 });
  const cached = path.join(dirs.cache, `${MC_VERSION}.json`);
  let version;
  try {
    const manifest = await getJson(ep.manifest);
    const entry = manifest.versions.find((v) => v.id === MC_VERSION);
    if (!entry) throw new Error('1.8.9 is missing from the version list');
    await download({ url: entry.url, dest: cached, sha1: entry.sha1 });
  } catch (e) {
    if (!fs.existsSync(cached)) throw e; // offline is fine once installed
  }
  version = JSON.parse(fs.readFileSync(cached, 'utf8'));

  const clientPath = path.join(gameDir, 'versions', MC_VERSION, `${MC_VERSION}.jar`);
  const tasks = [{ ...version.downloads.client, dest: clientPath }];
  const libs = new Map();
  const nativeJars = [];
  for (const lib of version.libraries) {
    if (!allowed(lib.rules, os)) continue;
    const d = lib.downloads || {};
    if (d.artifact) {
      const dest = safeJoin(dirs.libraries, d.artifact.path);
      libs.set(libKey(lib.name), dest);
      tasks.push({ url: d.artifact.url, sha1: d.artifact.sha1, dest });
    }
    const classifier = lib.natives && lib.natives[os] && lib.natives[os].replace('${arch}', '64');
    const nat = classifier && d.classifiers && d.classifiers[classifier];
    if (nat) {
      const dest = safeJoin(dirs.libraries, nat.path);
      nativeJars.push(dest);
      tasks.push({ url: nat.url, sha1: nat.sha1, dest });
    }
  }

  // Mojang's logging config is what protects 1.8.9 against the Log4Shell exploit.
  let logArgument = null;
  const logging = version.logging && version.logging.client;
  if (logging) {
    const dest = safeJoin(path.join(dirs.assets, 'log_configs'), logging.file.id);
    tasks.push({ url: logging.file.url, sha1: logging.file.sha1, dest });
    logArgument = logging.argument.replace('${path}', dest);
  }
  await downloadAll(tasks, 'Downloading game files', onProgress);

  const forge = await installForge(dirs, ep, onProgress);
  const forgeLibs = new Map();
  const forgeTasks = [];
  for (const lib of forge.info.libraries) {
    if (lib.clientreq === false) continue;
    if (lib.name === forge.forgeName) { forgeLibs.set(libKey(lib.name), forge.forgeJar); continue; }
    const rel = mavenPath(lib.name);
    const dest = safeJoin(dirs.libraries, rel);
    const key = libKey(lib.name);
    forgeLibs.set(key, dest);
    // Mirrors, most likely first. Every one of them is an official repository.
    const bases = lib.url ? [ep.forgeMaven, ep.libraries, ep.central] : [ep.libraries, ep.central, ep.forgeMaven];
    if (!(libs.get(key) === dest)) forgeTasks.push({ urls: bases.filter(Boolean).map((b) => b + rel), sha1: lib.checksums, dest });
  }
  if (!forgeLibs.has(libKey(forge.forgeName))) forgeLibs.set(libKey(forge.forgeName), forge.forgeJar);
  await downloadAll(forgeTasks, 'Downloading Forge libraries', onProgress);

  const indexFile = path.join(dirs.assets, 'indexes', `${version.assetIndex.id}.json`);
  await download({ url: version.assetIndex.url, sha1: version.assetIndex.sha1, dest: indexFile });
  const objects = JSON.parse(fs.readFileSync(indexFile, 'utf8')).objects;
  await downloadAll(Object.values(objects).map(({ hash }) => {
    if (!/^[0-9a-f]{40}$/.test(hash)) throw new Error('Bad asset hash');
    const rel = `${hash.slice(0, 2)}/${hash}`;
    return { url: ep.resources + rel, sha1: hash, dest: path.join(dirs.assets, 'objects', rel) };
  }), 'Downloading assets', onProgress);

  onProgress({ label: 'Unpacking natives', done: 0, total: 1 });
  for (const jar of nativeJars) {
    for (const [name, read] of readZip(fs.readFileSync(jar))) {
      if (name.startsWith('META-INF/') || name.endsWith('/')) continue;
      const dest = safeJoin(dirs.natives, name);
      try { fs.writeFileSync(dest, read()); } catch (e) { if (!fs.existsSync(dest)) throw e; }
    }
  }
  if (hasClient) fs.copyFileSync(clientJar, path.join(dirs.mods, CLIENT_JAR));
  fs.writeFileSync(marker(gameDir), JSON.stringify({ forge: FORGE_VERSION }));
  onProgress({ label: 'Ready', done: 1, total: 1 });

  const merged = new Map([...libs, ...forgeLibs]); // Forge's versions win
  return {
    client: fs.existsSync(path.join(dirs.mods, CLIENT_JAR)),
    dirs,
    classpath: [...merged.values(), clientPath],
    mainClass: forge.info.mainClass,
    argumentTemplate: forge.info.minecraftArguments,
    assetIndex: version.assetIndex.id,
    versionName: forge.info.id || `1.8.9-forge`,
    logArgument,
  };
}

module.exports = { install, marker, allowed, mavenPath, MC_VERSION, FORGE_VERSION, CLIENT_JAR };
