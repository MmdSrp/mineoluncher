'use strict';
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

/** Join untrusted relative paths without letting them escape `root`. */
function safeJoin(root, rel) {
  const out = path.resolve(root, rel);
  if (!out.startsWith(path.resolve(root) + path.sep)) throw new Error('Unsafe path in download metadata: ' + rel);
  return out;
}

function sha1File(file) {
  return crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}

async function request(url, options = {}) {
  let res;
  try {
    res = await fetch(url, { ...options, signal: AbortSignal.timeout(options.timeout || 60000) });
  } catch (e) {
    throw new Error(`Could not reach ${new URL(url).host}. Check your internet connection.`);
  }
  return res;
}

async function getJson(url, options) {
  const res = await request(url, options);
  if (!res.ok) throw new Error(`${new URL(url).host} answered ${res.status} for ${new URL(url).pathname}`);
  return res.json();
}

/** Download to a temp file, verify SHA-1, then rename. Existing valid files are skipped. */
async function download({ url, dest, sha1 }, attempts = 3) {
  if (fs.existsSync(dest) && (!sha1 || sha1File(dest) === sha1)) return false;
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  for (let i = 1; ; i++) {
    try {
      const res = await request(url, { timeout: 300000 });
      if (!res.ok) throw new Error(`Download failed (${res.status}): ${url}`);
      const data = Buffer.from(await res.arrayBuffer());
      if (sha1 && crypto.createHash('sha1').update(data).digest('hex') !== sha1) {
        throw new Error('Checksum mismatch: ' + url);
      }
      fs.writeFileSync(dest + '.part', data);
      fs.renameSync(dest + '.part', dest);
      return true;
    } catch (e) {
      if (i >= attempts) throw e;
      await new Promise((r) => setTimeout(r, 400 * i));
    }
  }
}

async function downloadAll(tasks, label, onProgress = () => {}, concurrency = 8) {
  const unique = [...new Map(tasks.map((t) => [t.dest, t])).values()];
  let next = 0;
  let done = 0;
  let failed = null;
  onProgress({ label, done, total: unique.length });
  await Promise.all(Array.from({ length: concurrency }, async () => {
    while (next < unique.length && !failed) {
      const task = unique[next++];
      try {
        await download(task);
        onProgress({ label, done: ++done, total: unique.length });
      } catch (e) {
        failed = e;
      }
    }
  }));
  if (failed) throw failed;
}

module.exports = { safeJoin, sha1File, request, getJson, download, downloadAll };
