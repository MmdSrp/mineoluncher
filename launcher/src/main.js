'use strict';
const path = require('path');
const fs = require('fs');
const os = require('os');
const { app, BrowserWindow, ipcMain, dialog, shell, safeStorage, Notification } = require('electron');
const endpoints = require('./core/endpoints');
const auth = require('./core/auth');
const shop = require('./core/shop');
const { Store, PROFILES } = require('./core/store');
const { install, marker, MC_VERSION, CLIENT_JAR } = require('./core/install');
const { resolveJava, javaVersion, isJava8 } = require('./core/java');
const { buildArgs, writeActiveProfile, launch } = require('./core/launch');
const { getJson } = require('./core/util');

let win;
let store;
let busy = false;
let game = null;
let loginId = 0;

const send = (channel, data) => { if (win && !win.isDestroyed()) win.webContents.send(channel, data); };

const clientJar = () => store.settings.clientJar || (app.isPackaged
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
    installed: fs.existsSync(marker(store.settings.gameDir)),
    clientInstalled: fs.existsSync(jar),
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

/** Run a store call with the saved website account; forget the account if the store no longer accepts it. */
async function withShop(fn) {
  const s = store.shopSession();
  if (!s) throw new Error('Sign in to the store first.');
  try { return await fn(s); } catch (e) {
    if (e.code === 'auth') { store.setShop(s.site, s.username, null); send('state', state()); }
    throw e;
  }
}

const shopMe = () => withShop((s) => shop.api(s.site, 'me', {}, s.token));

async function shopItems(me) {
  const { siteUrl } = store.settings;
  const items = await Promise.all(me.items.map(async (item) => {
    const png = await shop.capeImage(siteUrl, item.id);
    return { ...item, image: png ? 'data:image/png;base64,' + png.toString('base64') : '' };
  }));
  return { ...me, items };
}

/** Put the cape settings into a game folder. A store that is down never stops the game. */
async function syncCosmetics(gameDir, session) {
  const { siteUrl } = store.settings;
  if (!siteUrl) return;
  try {
    let cape = null;
    const s = store.shopSession();
    if (s) {
      if (session && !session.offline) await shop.linkMinecraft({ site: s.site, token: s.token, session, sessionServer: endpoints.session });
      const me = await shopMe();
      const worn = me.items.find((i) => i.equipped);
      if (worn) cape = await shop.capeImage(s.site, worn.id);
    }
    shop.writeCosmetics(gameDir, siteUrl, cape);
  } catch (e) {
    send('log', 'Store: ' + e.message + '\n');
  }
}

let watcher;
/** After "Buy" the bank page is in the browser; watch the account and announce the new cape. */
function watchPurchase(id, everyMs = 4000, until = Date.now() + 15 * 60000) {
  clearTimeout(watcher);
  watcher = setTimeout(async () => {
    try {
      const me = await shopMe();
      const item = me.items.find((i) => i.id === id);
      if (item && item.owned) {
        send('purchase', item.name);
        shell.beep();
        if (Notification.isSupported()) new Notification({ title: 'Mineo', body: `${item.name} ✓` }).show();
        if (win) win.flashFrame(true);
        return;
      }
    } catch (e) {
      if (e.code === 'auth') return;
    }
    if (Date.now() < until) watchPurchase(id, everyMs, until);
  }, everyMs);
}

async function play() {
  if (game) throw new Error('Minecraft is already running');
  return exclusive(async () => {
    const uuid = store.activeAccount;
    if (!uuid) throw new Error('Choose an account before playing');
    const { clientId, gameDir, profile, closeOnLaunch } = store.settings;
    const account = store.accounts.find((a) => a.uuid === uuid);
    let session;
    if (account.offline) {
      session = { name: account.name, uuid, accessToken: '0', offline: true };
    } else {
      onProgress({ label: 'Signing in', done: 0, total: 1 });
      const ms = await auth.refresh({ clientId, endpoints, refreshToken: store.refreshTokenFor(uuid) });
      session = await auth.minecraftSession({ endpoints, msAccessToken: ms.access_token });
      store.putAccount({ uuid: session.uuid, name: session.name, refreshToken: ms.refresh_token });
    }
    const { installed, java } = await runInstall();
    writeActiveProfile(gameDir, profile);
    await syncCosmetics(gameDir, session);
    onProgress({ label: 'Starting Minecraft', done: 1, total: 1 });
    if (!installed.client) send('log', 'Mineo client jar not found: starting plain Forge 1.8.9 without the Mineo features.\n');
    const args = buildArgs({ installed, account: session, settings: store.settings });
    const redact = (t) => (session.offline ? t : t.split(session.accessToken).join('<token>'));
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
  handle('account-offline', (name) => { store.addOffline(String(name || '').trim()); return state(); });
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
  handle('browse-jar', async () => {
    const r = await dialog.showOpenDialog(win, { properties: ['openFile'], filters: [{ name: 'Mineo client', extensions: ['jar'] }] });
    if (!r.canceled) store.update({ clientJar: r.filePaths[0] });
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
  handle('window', (action) => {
    if (action === 'min') win.minimize();
    else if (action === 'max') (win.isMaximized() ? win.unmaximize() : win.maximize());
    else if (action === 'close') win.close();
  });
  handle('export-mod', async () => {
    if (!fs.existsSync(clientJar())) throw new Error('This build has no Mineo client jar to copy.');
    const mods = path.join(app.getPath('appData'), '.minecraft', 'mods');
    fs.mkdirSync(mods, { recursive: true });
    fs.copyFileSync(clientJar(), path.join(mods, CLIENT_JAR));
    await syncCosmetics(path.dirname(mods));
    return mods;
  });
  handle('browse-wallpaper', async () => {
    const r = await dialog.showOpenDialog(win, { properties: ['openFile'], filters: [{ name: 'Images', extensions: ['jpg', 'jpeg', 'png', 'webp'] }] });
    if (!r.canceled) store.update({ wallpaper: 'custom', wallpaperPath: r.filePaths[0] });
    return state();
  });
  handle('wallpaper', () => {
    const file = store.settings.wallpaperPath;
    if (!file || !fs.existsSync(file) || fs.statSync(file).size > 25e6) return '';
    const ext = path.extname(file).slice(1).toLowerCase();
    return `data:image/${ext === 'jpg' ? 'jpeg' : ext};base64,${fs.readFileSync(file).toString('base64')}`;
  });
  handle('shop-login', async ({ username, password } = {}) => {
    const { siteUrl } = store.settings;
    const r = await shop.api(siteUrl, 'login', { username: String(username || ''), password: String(password || '') });
    store.setShop(siteUrl, r.username, r.token);
    return state();
  });
  handle('shop-logout', async () => {
    const s = store.shopSession();
    if (s) await shop.api(s.site, 'logout', {}, s.token).catch(() => {});
    store.setShop('', '', null);
    return state();
  });
  handle('shop-me', async () => shopItems(await shopMe()));
  handle('shop-equip', async (id) => shopItems(await withShop((s) => shop.api(s.site, 'equip', { item: String(id) }, s.token))));
  handle('shop-buy', async (id) => {
    const { url } = await withShop((s) => shop.api(s.site, 'buy', { item: String(id) }, s.token));
    if (!shop.normalizeSite(url)) throw new Error('The store sent an unsafe payment address.');
    await shell.openExternal(url);
    watchPurchase(String(id));
  });
  handle('shop-register', () => { if (store.settings.siteUrl) shell.openExternal(store.settings.siteUrl + '/index.php'); });
  handle('open-link', (url) => { if (/^https:\/\//.test(url)) shell.openExternal(url); });
}

function createWindow() {
  win = new BrowserWindow({
    width: 1180, height: 740, minWidth: 940, minHeight: 620, backgroundColor: '#0b0d12',
    frame: false, show: false, // the page draws its own title bar
    title: 'Mineo Launcher', autoHideMenuBar: true, icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, sandbox: true },
  });
  win.once('ready-to-show', () => win.show());
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (e) => e.preventDefault());
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
}

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => { if (win) { win.show(); if (win.isMinimized()) win.restore(); win.focus(); } });
  app.whenReady().then(() => {
    store = new Store(app.getPath('userData'), crypt);
    register();
    createWindow();
  });
}

app.on('window-all-closed', () => app.quit());
