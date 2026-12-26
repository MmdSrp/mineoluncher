'use strict';
const fs = require('fs');
const path = require('path');
const { execFile } = require('child_process');
const { safeJoin, getJson, downloadAll } = require('./util');

function javaVersion(exe) {
  const console = exe.replace(/javaw\.exe$/i, 'java.exe');
  if (console !== exe && fs.existsSync(console)) exe = console;
  return new Promise((resolve) => {
    execFile(exe, ['-version'], { timeout: 15000 }, (err, stdout, stderr) => {
      const m = /version "([^"]+)"/.exec(String(stderr) + String(stdout));
      resolve(!err && m ? m[1] : null);
    });
  });
}

/** Forge 1.8.9 only runs on Java 8. */
const isJava8 = (v) => !!v && v.startsWith('1.8.');

/** Download Mojang's official Java 8 runtime (the one the vanilla launcher uses for 1.8.9). */
async function downloadRuntime({ gameDir, endpoints, onProgress }) {
  if (process.platform !== 'win32') throw new Error('Automatic Java download is Windows only. Set a Java 8 path in Settings.');
  const all = await getJson(endpoints.javaRuntimes);
  const entry = all['windows-x64'] && all['windows-x64']['jre-legacy'] && all['windows-x64']['jre-legacy'][0];
  if (!entry) throw new Error('No Java 8 runtime listed for Windows');
  const manifest = await getJson(entry.manifest.url);
  const root = path.join(gameDir, 'runtime', 'jre-legacy');
  const tasks = [];
  for (const [rel, file] of Object.entries(manifest.files)) {
    if (file.type !== 'file') continue;
    tasks.push({ url: file.downloads.raw.url, sha1: file.downloads.raw.sha1, dest: safeJoin(root, rel) });
  }
  await downloadAll(tasks, 'Downloading Java 8', onProgress);
  return path.join(root, 'bin', 'javaw.exe');
}

async function resolveJava({ javaPath, gameDir, endpoints, onProgress }) {
  if (javaPath) {
    const v = await javaVersion(javaPath);
    if (!isJava8(v)) {
      throw new Error(v ? `Forge 1.8.9 needs Java 8, but the selected Java is ${v}.` : 'The selected Java path does not run.');
    }
    return javaPath;
  }
  const bundled = path.join(gameDir, 'runtime', 'jre-legacy', 'bin', 'javaw.exe');
  if (fs.existsSync(bundled) && isJava8(await javaVersion(bundled))) return bundled;
  return downloadRuntime({ gameDir, endpoints, onProgress });
}

module.exports = { javaVersion, isJava8, resolveJava };
