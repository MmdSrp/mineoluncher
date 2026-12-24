'use strict';
const fs = require('fs');
const path = require('path');
const os = require('os');

const PROFILES = ['BedWars', 'PvP', 'Performance'];

function defaults(dataDir) {
  return {
    ramMb: Math.min(2048, Math.floor(os.totalmem() / 2097152)),
    javaPath: '', gameDir: path.join(dataDir, 'game'), jvmArgs: '', gameArgs: '',
    width: 1280, height: 720, fullscreen: false, server: '', closeOnLaunch: false,
    profile: 'BedWars', clientId: '', reduceMotion: false,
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
  }

  save() {
    fs.mkdirSync(this.dataDir, { recursive: true });
    const data = { settings: this.settings, accounts: this.accounts, activeAccount: this.activeAccount };
    fs.writeFileSync(this.file + '.tmp', JSON.stringify(data, null, 2));
    fs.renameSync(this.file + '.tmp', this.file);
  }

  update(patch) {
    this.settings = sanitize({ ...this.settings, ...patch }, defaults(this.dataDir));
    this.save();
    return this.settings;
  }

  putAccount({ uuid, name, refreshToken }) {
    const entry = { uuid, name, token: this.crypt.encrypt(refreshToken) };
    this.accounts = [...this.accounts.filter((a) => a.uuid !== uuid), entry];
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
    return a ? this.crypt.decrypt(a.token) : null;
  }

  publicState() {
    return {
      settings: this.settings,
      accounts: this.accounts.map(({ uuid, name }) => ({ uuid, name })),
      activeAccount: this.activeAccount,
    };
  }
}

module.exports = { Store, sanitize, defaults, PROFILES };
