'use strict';
const fs = require('fs');
const path = require('path');
const os = require('os');

const crypto = require('crypto');

const { normalizeSite } = require('./shop');
const SITE = require('./site');

const PROFILES = ['BedWars', 'PvP', 'Performance'];

/** The UUID vanilla servers in offline mode derive from a player name. */
function offlineUuid(name) {
  const b = crypto.createHash('md5').update('OfflinePlayer:' + name).digest();
  b[6] = (b[6] & 0x0f) | 0x30;
  b[8] = (b[8] & 0x3f) | 0x80;
  return b.toString('hex');
}

function defaults(dataDir) {
  return {
    ramMb: Math.min(2048, Math.floor(os.totalmem() / 2097152)),
    javaPath: '', gameDir: path.join(dataDir, 'game'), jvmArgs: '', gameArgs: '',
    width: 1280, height: 720, fullscreen: false, server: '', closeOnLaunch: false,
    profile: 'BedWars', clientId: '', clientJar: '', reduceMotion: false,
    lang: 'fa', wallpaper: '1', wallpaperPath: '', setupDone: false,
    siteUrl: SITE,
  };
}

/** Coerce untrusted values (renderer input, edited file) to valid settings. */
function sanitize(input, base) {
  const out = { ...base };
  for (const [k, v] of Object.entries(input || {})) {
    if (k in base && typeof v === typeof base[k]) out[k] = v;
  }
  const clamp = (v, lo, hi, d) => (Number.isFinite(v) ? Math.min(hi, Math.max(lo, Math.round(v))) : d);
  const maxRam = Math.max(1024, Math.floor(os.totalmem() / 1048576) - 1024);
  out.ramMb = clamp(out.ramMb, 512, maxRam, base.ramMb);
  out.width = clamp(out.width, 640, 7680, 1280);
  out.height = clamp(out.height, 480, 4320, 720);
  if (!out.gameDir.trim()) out.gameDir = base.gameDir;
  if (!PROFILES.includes(out.profile)) out.profile = 'BedWars';
  if (!['fa', 'en'].includes(out.lang)) out.lang = 'fa';
  out.siteUrl = out.siteUrl.trim() ? normalizeSite(out.siteUrl) : '';
  if (!['1', '2', 'custom'].includes(out.wallpaper)) out.wallpaper = '1';
  if (!/^[A-Za-z0-9._-]*(:\d{1,5})?$/.test(out.server)) out.server = '';
  return out;
}

class Store {
  /** `crypt` encrypts refresh tokens at rest (Electron safeStorage in the app). */
  constructor(dataDir, crypt) {
    this.dataDir = dataDir;
    this.crypt = crypt;
    this.file = path.join(dataDir, 'mineo.json');
    let saved = {};
    try { saved = JSON.parse(fs.readFileSync(this.file, 'utf8')); } catch (e) {
      if (e.code !== 'ENOENT') fs.copyFileSync(this.file, this.file + '.bak');
    }
    this.settings = sanitize(saved.settings, defaults(dataDir));
    this.accounts = Array.isArray(saved.accounts) ? saved.accounts : [];
    this.activeAccount = saved.activeAccount || null;
    this.shop = saved.shop || null;
    // Set once a Microsoft account that owns the game has signed in on this PC.
    this.ownerVerified = saved.ownerVerified === true || this.accounts.some((a) => !a.offline);
  }

  save() {
    fs.mkdirSync(this.dataDir, { recursive: true });
    const data = { settings: this.settings, accounts: this.accounts, activeAccount: this.activeAccount, ownerVerified: this.ownerVerified, shop: this.shop };
    fs.writeFileSync(this.file + '.tmp', JSON.stringify(data, null, 2));
    fs.renameSync(this.file + '.tmp', this.file);
  }

  update(patch) {
    this.settings = sanitize({ ...this.settings, ...patch }, defaults(this.dataDir));
    this.save();
    return this.settings;
  }

  /** The website account for cosmetics. It is tied to the address it was made on. */
  setShop(site, username, token) {
    this.shop = token ? { site, username, token: this.crypt.encrypt(token) } : null;
    this.save();
  }

  shopSession() {
    const s = this.shop;
    return s && s.site === this.settings.siteUrl ? { site: s.site, username: s.username, token: this.crypt.decrypt(s.token) } : null;
  }

  putAccount({ uuid, name, refreshToken }) {
    const entry = { uuid, name, token: this.crypt.encrypt(refreshToken) };
    this.accounts = [...this.accounts.filter((a) => a.uuid !== uuid), entry];
    this.activeAccount = uuid;
    this.ownerVerified = true;
    this.save();
  }

  addOffline(name) {
    if (!this.ownerVerified) throw new Error('Offline profiles unlock after one Microsoft sign-in with an account that owns Minecraft.');
    if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) throw new Error('Use 3 to 16 letters, numbers or _ for the name.');
    const uuid = offlineUuid(name);
    this.accounts = [...this.accounts.filter((a) => a.uuid !== uuid), { uuid, name, offline: true }];
    this.activeAccount = uuid;
    this.save();
  }

  removeAccount(uuid) {
    this.accounts = this.accounts.filter((a) => a.uuid !== uuid);
    if (this.activeAccount === uuid) this.activeAccount = this.accounts[0] ? this.accounts[0].uuid : null;
    this.save();
  }

  select(uuid) {
    if (this.accounts.some((a) => a.uuid === uuid)) { this.activeAccount = uuid; this.save(); }
  }

  refreshTokenFor(uuid) {
    const a = this.accounts.find((x) => x.uuid === uuid);
    return a && a.token ? this.crypt.decrypt(a.token) : null;
  }

  publicState() {
    return {
      settings: this.settings,
      accounts: this.accounts.map(({ uuid, name, offline }) => ({ uuid, name, offline: !!offline })),
      ownerVerified: this.ownerVerified,
      activeAccount: this.activeAccount,
      shopUser: this.shop && this.shop.site === this.settings.siteUrl ? this.shop.username : null,
    };
  }
}

module.exports = { Store, sanitize, defaults, offlineUuid, PROFILES };
