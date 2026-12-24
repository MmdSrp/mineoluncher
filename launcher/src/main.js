'use strict';
const path = require('path');
const fs = require('fs');
const os = require('os');
const { app, BrowserWindow, ipcMain, dialog, shell, safeStorage } = require('electron');
const endpoints = require('./core/endpoints');
const auth = require('./core/auth');
const { Store, PROFILES } = require('./core/store');
const { install, MC_VERSION, CLIENT_JAR } = require('./core/install');
const { resolveJava, javaVersion, isJava8 } = require('./core/java');
const { buildArgs, writeActiveProfile, launch } = require('./core/launch');
const { getJson } = require('./core/util');

let win;
let store;
let busy = false;
let game = null;
let loginId = 0;

const send = (channel, data) => { if (win && !win.isDestroyed()) win.webContents.send(channel, data); };

const clientJar = () => (app.isPackaged
  ? path.join(process.resourcesPath, CLIENT_JAR)
  : path.join(__dirname, '..', 'resources', CLIENT_JAR));

const crypt = {
  encrypt(text) {
    if (!safeStorage.isEncryptionAvailable()) throw new Error('This system cannot store sign-in tokens securely.');
    return safeStorage.encryptString(text).toString('base64');
  },
  decrypt: (b64) => safeStorage.decryptString(Buffer.from(b64, 'base64')),
};

function state() {
  const jar = path.join(store.settings.gameDir, 'mods', MC_VERSION, CLIENT_JAR);
  return {
    ...store.publicState(),
    installed: fs.existsSync(jar),
    clientBundled: fs.existsSync(clientJar()),
    running: !!game,
    busy,
    profiles: PROFILES,
    totalRamMb: Math.floor(os.totalmem() / 1048576),
    version: app.getVersion(),
  };
}

const onProgress = (p) => send('progress', p);

async function runInstall() {
  const { gameDir, javaPath } = store.settings;
  const installed = await install({ gameDir, endpoints, clientJar: clientJar(), onProgress });
  const java = await resolveJava({ javaPath, gameDir, endpoints, onProgress });
  onProgress({ label: 'Ready', done: 1, total: 1 });
  return { installed, java };
}

async function exclusive(fn) {
  if (busy) throw new Error('Another task is still running');
  busy = true;
  send('state', state());
  try { return await fn(); } finally { busy = false; send('state', state()); }
}

async function play() {
  if (game) throw new Error('Minecraft is already running');
  return exclusive(async () => {
    const uuid = store.activeAccount;
    if (!uuid) throw new Error('Sign in with Microsoft before playing');
    const { clientId, gameDir, profile, closeOnLaunch } = store.settings;
    onProgress({ label: 'Signing in', done: 0, total: 1 });
    const ms = await auth.refresh({ clientId, endpoints, refreshToken: store.refreshTokenFor(uuid) });
    const session = await auth.minecraftSession({ endpoints, msAccessToken: ms.access_token });
    store.putAccount({ uuid: session.uuid, name: session.name, refreshToken: ms.refresh_token });
    const { installed, java } = await runInstall();
    writeActiveProfile(gameDir, profile);
    onProgress({ label: 'Starting Minecraft', done: 1, total: 1 });
    const args = buildArgs({ installed, account: session, settings: store.settings });
    const redact = (t) => t.split(session.accessToken).join('<token>');
    game = await launch({
      javaPath: java, args, gameDir,
      onLog: (t) => send('log', redact(t)),
      onExit: (code) => { game = null; send('log', `Minecraft exited with code ${code}\n`); send('exit', code); send('state', state()); if (win) win.show(); },
    });
    if (closeOnLaunch) win.hide();
  });
}

async function login() {
  const id = ++loginId;
  const { clientId } = store.settings;
  const device = await auth.startDeviceCode({ clientId, endpoints });
  send('device-code', { code: device.user_code, url: device.verification_uri });
  shell.openExternal(device.verification_uri);
  const ms = await auth.pollDeviceCode({ clientId, endpoints, device, isCancelled: () => id !== loginId });
  const session = await auth.minecraftSession({ endpoints, msAccessToken: ms.access_token });
  store.putAccount({ uuid: session.uuid, name: session.name, refreshToken: ms.refresh_token });
  send('state', state());
}

async function news() {
  try {
    const data = await getJson(endpoints.news, { timeout: 10000 });
    const items = data.entries.filter((e) => /java/i.test(e.category || '') || e.newsType?.includes('Java')).slice(0, 6);
    return (items.length ? items : data.entries.slice(0, 6)).map((e) => ({
      title: e.title, text: e.text, date: e.date, tag: e.tag || e.category, link: e.readMoreLink,
    }));
  } catch (e) {
    return null;
  }
}

function register() {
  // Every handler returns {ok, value|error} so the UI can show plain messages.
  const handle = (name, fn) => ipcMain.handle(name, async (_e, arg) => {
    try { return { ok: true, value: await fn(arg) }; } catch (e) { return { ok: false, error: e.message }; }
  });
  handle('state', () => state());
  handle('settings', (patch) => { store.update(patch); return state(); });
  handle('login', login);
  handle('login-cancel', () => { loginId++; });
  handle('account-select', (uuid) => { store.select(uuid); return state(); });
  handle('account-remove', (uuid) => { store.removeAccount(uuid); return state(); });
  handle('install', () => exclusive(async () => { await runInstall(); }));
  handle('play', play);
  handle('stop', () => { if (game) game.kill(); });
  handle('news', news);
  handle('browse-dir', async () => {
    const r = await dialog.showOpenDialog(win, { properties: ['openDirectory', 'createDirectory'] });
    if (!r.canceled) store.update({ gameDir: r.filePaths[0] });
    return state();
  });
  handle('browse-java', async () => {
    const r = await dialog.showOpenDialog(win, { properties: ['openFile'] });
    if (!r.canceled) store.update({ javaPath: r.filePaths[0] });
    return state();
  });
  handle('test-java', async () => {
    const p = store.settings.javaPath;
    if (!p) return 'Automatic: Mojang Java 8 is downloaded on first install.';
    const v = await javaVersion(p);
    if (!v) throw new Error('That path does not run');
    if (!isJava8(v)) throw new Error(`Found Java ${v}; 1.8.9 with Forge needs Java 8`);
    return `Java ${v} works`;
  });
  handle('open-dir', async () => { fs.mkdirSync(store.settings.gameDir, { recursive: true }); await shell.openPath(store.settings.gameDir); });
  handle('open-link', (url) => { if (/^https:\/\//.test(url)) shell.openExternal(url); });
}

app.whenReady().then(() => {
  store = new Store(app.getPath('userData'), crypt);
  register();
  win = new BrowserWindow({
    width: 1180, height: 740, minWidth: 920, minHeight: 620, backgroundColor: '#0b0e17',
    title: 'Mineo Launcher', autoHideMenuBar: true, icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, sandbox: true },
  });
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (e) => e.preventDefault());
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
});

app.on('window-all-closed', () => app.quit());
