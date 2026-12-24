'use strict';
const { request } = require('./util');

async function post(url, body, form) {
  const res = await request(url, {
    method: 'POST',
    headers: { 'Content-Type': form ? 'application/x-www-form-urlencoded' : 'application/json', Accept: 'application/json' },
    body: form ? new URLSearchParams(body).toString() : JSON.stringify(body),
  });
  const data = await res.json().catch(() => ({}));
  return { ok: res.ok, status: res.status, data };
}

const SCOPE = 'XboxLive.signin offline_access';

async function startDeviceCode({ clientId, endpoints }) {
  if (!clientId) throw new Error('Add your Microsoft application (client) ID in Settings first. The README explains how to get one.');
  const r = await post(endpoints.msDevice, { client_id: clientId, scope: SCOPE }, true);
  if (!r.ok) throw new Error(r.data.error_description || 'Microsoft rejected the sign-in request');
  return r.data;
}

async function pollDeviceCode({ clientId, endpoints, device, isCancelled = () => false, sleep }) {
  const wait = sleep || ((ms) => new Promise((r) => setTimeout(r, ms)));
  let interval = device.interval || 5;
  const deadline = Date.now() + (device.expires_in || 900) * 1000;
  while (Date.now() < deadline) {
    await wait(interval * 1000);
    if (isCancelled()) throw new Error('Sign-in cancelled');
    const r = await post(endpoints.msToken, {
      grant_type: 'urn:ietf:params:oauth:grant-type:device_code', client_id: clientId, device_code: device.device_code,
    }, true);
    if (r.ok) return r.data;
    if (r.data.error === 'slow_down') interval += 5;
    else if (r.data.error !== 'authorization_pending') throw new Error(r.data.error_description || 'Sign-in failed');
  }
  throw new Error('The sign-in code expired. Try again.');
}

async function refresh({ clientId, endpoints, refreshToken }) {
  const r = await post(endpoints.msToken, { grant_type: 'refresh_token', client_id: clientId, refresh_token: refreshToken, scope: SCOPE }, true);
  if (!r.ok) throw new Error('Your Microsoft session expired. Remove the account and sign in again.');
  return r.data;
}

/** Microsoft token -> Xbox Live -> XSTS -> Minecraft token + profile. */
async function minecraftSession({ endpoints, msAccessToken }) {
  const xbl = await post(endpoints.xbl, {
    Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: 'd=' + msAccessToken },
    RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT',
  });
  if (!xbl.ok) throw new Error('Xbox Live sign-in failed');
  const xsts = await post(endpoints.xsts, {
    Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.data.Token] },
    RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT',
  });
  if (!xsts.ok) {
    const why = { 2148916233: 'This Microsoft account has no Xbox profile yet. Create one at xbox.com.', 2148916238: 'This is a child account. An adult must add it to a Microsoft family first.' };
    throw new Error(why[xsts.data.XErr] || 'Xbox security check failed');
  }
  const uhs = xbl.data.DisplayClaims.xui[0].uhs;
  const mc = await post(endpoints.mcLogin, { identityToken: `XBL3.0 x=${uhs};${xsts.data.Token}` });
  if (mc.status === 403) throw new Error('Minecraft services refused this client ID. It must be approved by Mojang (see README).');
  if (!mc.ok) throw new Error('Minecraft sign-in failed');
  const res = await request(endpoints.mcProfile, { headers: { Authorization: 'Bearer ' + mc.data.access_token } });
  if (res.status === 404) throw new Error('This account does not own Minecraft: Java Edition.');
  if (!res.ok) throw new Error('Could not load the Minecraft profile');
  const profile = await res.json();
  return { accessToken: mc.data.access_token, name: profile.name, uuid: profile.id };
}

module.exports = { startDeviceCode, pollDeviceCode, refresh, minecraftSession };
