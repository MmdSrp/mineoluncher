'use strict';
/** Client for the Mineo store (website/public/api.php). Cosmetics only: it has no part in signing in to Minecraft. */
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const { request } = require('./util');

/** HTTPS only (plain HTTP just for a test server on this machine). Returns '' if not acceptable. */
function normalizeSite(url) {
  try {
    const u = new URL(String(url).trim());
    const local = u.protocol === 'http:' && ['127.0.0.1', 'localhost'].includes(u.hostname);
    if (u.protocol !== 'https:' && !local) return '';
    return (u.origin + u.pathname).replace(/\/+$/, '');
  } catch (e) {
    return '';
  }
}

async function api(site, action, body = {}, token) {
  if (!site) throw new Error('Set the store address first.');
  const headers = { 'Content-Type': 'application/json', ...(token ? { 'X-Auth-Token': token } : {}) };
  const res = await request(`${site}/api.php?do=${action}`, { method: 'POST', headers, body: JSON.stringify(body) });
  let data;
  try { data = await res.json(); } catch (e) { throw new Error('The store did not answer correctly. Check its address.'); }
  if (!res.ok) throw Object.assign(new Error(data.error || 'Store error'), { code: data.code });
  return data;
}

/** A cape picture from the store, or null. */
async function capeImage(site, id) {
  const res = await request(`${site}/api.php?do=preview&id=${encodeURIComponent(id)}`);
  if (!res.ok) return null;
  const data = Buffer.from(await res.arrayBuffer());
  return data.length <= 65536 && data.subarray(1, 4).toString() === 'PNG' ? data : null;
}

/** Tell the in-game mod where the store is and which cape this player wears. */
function writeCosmetics(gameDir, site, cape) {
  const dir = path.join(gameDir, 'config', 'mineo');
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, 'cosmetics.properties'), `site=${site}\n`);
  if (cape) fs.writeFileSync(path.join(dir, 'cape.png'), cape);
  else fs.rmSync(path.join(dir, 'cape.png'), { force: true });
}

/**
 * Prove to the store which Minecraft player this account is, using Mojang's standard server-join
 * handshake, so other Mineo players can see the cape. The Minecraft token goes to Mojang only.
 */
async function linkMinecraft({ site, token, session, sessionServer }) {
  const serverId = crypto.randomBytes(20).toString('hex');
  const res = await request(`${sessionServer}/session/minecraft/join`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ accessToken: session.accessToken, selectedProfile: session.uuid.replace(/-/g, ''), serverId }),
  });
  if (!res.ok) throw new Error(`Mojang refused the account check (${res.status})`);
  return api(site, 'link', { username: session.name, serverId }, token);
}

module.exports = { normalizeSite, api, capeImage, writeCosmetics, linkMinecraft };
