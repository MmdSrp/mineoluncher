'use strict';
const $ = (s) => document.querySelector(s);
const $$ = (s) => [...document.querySelectorAll(s)];
let state = null;

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children);
  return node;
}

let toastTimer;
function toast(text, good = false) {
  const box = $('#toast');
  box.textContent = tm(text);
  box.className = 'show' + (good ? ' good' : '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => (box.className = ''), 7000);
}

async function call(name, arg) {
  const r = await window.mineo.call(name, arg);
  if (!r.ok) { toast(r.error); return undefined; }
  if (r.value && r.value.settings) render(r.value);
  return r.value === undefined ? true : r.value;
}

function show(page) {
  $$('.page').forEach((p) => p.classList.toggle('active', p.id === 'page-' + page));
  $$('nav button').forEach((b) => b.classList.toggle('active', b.dataset.page === page));
  $('main').scrollTop = 0;
}

const PROFILE_IDS = ['BedWars', 'PvP', 'Performance'];
const initial = (name) => el('b', { className: 'avatar', textContent: name ? name[0].toUpperCase() : '?' });

function translate() {
  document.documentElement.lang = lang;
  document.documentElement.dir = lang === 'fa' ? 'rtl' : 'ltr';
  $$('[data-i18n]').forEach((n) => (n.textContent = t(n.dataset.i18n)));
  $$('[data-i18n-ph]').forEach((n) => (n.placeholder = t(n.dataset.i18nPh)));
  $$('[data-lang-set]').forEach((b) => b.classList.toggle('selected', b.dataset.langSet === lang));
}

let wallKey = '';
async function applyWallpaper(s) {
  const key = s.wallpaper + '|' + s.wallpaperPath;
  if (key === wallKey) return;
  wallKey = key;
  const custom = s.wallpaper === 'custom' ? await call('wallpaper') : '';
  const url = custom || `wall/${s.wallpaper === 'custom' ? '1' : s.wallpaper}.jpg`;
  document.body.style.setProperty('--wall', `url("${url}")`);
}

function render(next) {
  state = next;
  const s = state.settings;
  if (lang !== s.lang) { lang = s.lang; translate(); renderNews(); }
  applyWallpaper(s);
  $$('[data-wall]').forEach((b) => b.classList.toggle('selected', b.dataset.wall === s.wallpaper));
  $$('#profiles button').forEach((b) => {
    const on = b.dataset.id === s.profile;
    b.classList.toggle('selected', on);
    b.setAttribute('aria-checked', on);
  });
  $('#pdesc').textContent = t(s.profile);
  $$('input[type=range]').forEach((r) => (r.max = Math.min(16384, state.totalRamMb - 1024)));
  $$('[data-setting]').forEach((input) => {
    if (input === document.activeElement && input.type !== 'range') return;
    if (input.type === 'checkbox') input.checked = s[input.dataset.setting];
    else input.value = s[input.dataset.setting];
  });
  document.body.classList.toggle('still', s.reduceMotion);
  const ram = (s.ramMb / 1024).toFixed(2).replace(/\.?0+$/, '') + ' GB';
  $('#s-ram').textContent = ram;
  $('#ramv').textContent = ram;
  $$('.ramv').forEach((n) => (n.textContent = ram));
  $('#s-server').textContent = s.server || t('mainMenu');
  $('#s-client').textContent = state.clientBundled || state.clientInstalled ? t('included') : t('missing');
  $('#no-jar').classList.toggle('hidden', state.clientBundled || state.clientInstalled);
  $('#export').disabled = !state.clientBundled;

  const active = state.accounts.find((a) => a.uuid === state.activeAccount);
  const who = $('#who');
  who.querySelector('.avatar').textContent = active ? active.name[0].toUpperCase() : '?';
  who.querySelector('strong').textContent = active ? active.name : t('signedOut');
  who.querySelector('small').textContent = active ? t(active.offline ? 'offlineKind' : 'msKind') : t('addOne');
  const status = t(state.running ? 'running' : state.busy ? 'working' : state.installed ? 'ready' : 'notInstalled');
  $('#s-mode').textContent = active ? t(active.offline ? 'offlineKind' : 'msKind') : t('signedOut');
  $('#s-status').textContent = status;
  $('#i-status').textContent = status;
  const play = $('#play');
  play.querySelector('span').textContent = t(state.running ? 'running' : state.busy ? 'wait' : !active ? 'signIn' : 'launch');
  play.disabled = state.running || state.busy;
  for (const b of [$('#install'), $('#w-install')]) b.disabled = state.busy || state.running;
  $('#install').textContent = t(state.installed ? 'repair' : 'install');
  $('#w-install').textContent = t(state.installed ? 'repair' : 'installNow');
  $('#w-done').classList.toggle('hidden', !state.installed || state.busy);
  if (!state.busy) $$('.progress').forEach((p) => p.classList.add('hidden'));
  $('#stop').classList.toggle('hidden', !state.running);
  $('#need-id').classList.toggle('hidden', !!s.clientId);
  if (!logText) $('#log').textContent = t('logEmpty');
  renderShop();

  $('#add-offline').disabled = !state.ownerVerified;
  $('#offline-name').disabled = !state.ownerVerified;
  $('#offline-note').textContent = t(state.ownerVerified ? 'offlineOpen' : 'offlineLocked');
  $('#accounts').replaceChildren(...state.accounts.map((a) => {
    const on = a.uuid === state.activeAccount;
    return el('div', { className: 'card account' + (on ? ' active' : '') }, initial(a.name),
      el('div', {}, el('strong', { textContent: a.name }), el('p', { className: 'muted', textContent: t(a.offline ? 'offlineKind' : 'msKind') })),
      el('button', { className: 'btn', textContent: t(on ? 'selected' : 'select'), disabled: on, onclick: () => call('account-select', a.uuid) }),
      el('button', { className: 'btn danger', textContent: t('remove'), onclick: () => call('account-remove', a.uuid) }));
  }));
}

function buildProfiles() {
  $('#profiles').replaceChildren(...PROFILE_IDS.map((id) => {
    const b = el('button', { type: 'button', textContent: id, onclick: () => call('settings', { profile: id }) });
    b.dataset.id = id;
    b.setAttribute('role', 'radio');
    return b;
  }));
}

/* ---------- store ---------- */
let shopData = null;
let shopFor = '';
function renderShop() {
  const site = state.settings.siteUrl;
  const user = state.shopUser;
  // The address field stays while there is no account, so a typo can be fixed.
  $('#shop-site').classList.toggle('hidden', !!user);
  $('#shop-login').classList.toggle('hidden', !site || !!user);
  $('#shop-main').classList.toggle('hidden', !user);
  if (!user) { shopData = null; shopFor = ''; return; }
  $('#shop-name').textContent = user;
  if (shopFor !== site + user) { shopFor = site + user; loadShop(); } else drawItems();
}
async function loadShop(action = 'shop-me', arg) {
  const data = await call(action, arg);
  if (data && data.items) { shopData = data; drawItems(); }
}
function drawItems() {
  if (!shopData) return;
  $('#shop-items').replaceChildren(...shopData.items.map((c) => {
    const picture = el('i', { className: 'cape' });
    picture.style.backgroundImage = `url("${c.image}")`;
    const price = c.price ? `${c.price.toLocaleString(lang === 'fa' ? 'fa-IR' : 'en-US')} ${t('toman')}` : t('free');
    const button = el('button', {
      className: 'btn' + (c.owned ? '' : ' primary'),
      textContent: t(c.equipped ? 'takeOff' : c.owned ? 'wear' : 'buy'),
      onclick: async () => {
        if (c.owned) return loadShop('shop-equip', c.equipped ? '' : c.id);
        if (await call('shop-buy', c.id)) toast(t('paying'), true);
      },
    });
    button.dataset.cape = c.id;
    return el('div', { className: 'card cape-card' + (c.equipped ? ' active' : '') }, picture, el('strong', { textContent: c.name, dir: 'ltr' }), el('small', { className: 'muted', textContent: price }), button);
  }));
}

/* ---------- setup wizard ---------- */
let step = 0;
function wizard(to) {
  step = to;
  $$('#wizard .step').forEach((n) => n.classList.toggle('hidden', Number(n.dataset.step) !== step));
  $$('#wizard .steps li').forEach((n, i) => { n.classList.toggle('on', i <= step); });
  $('#w-back').classList.toggle('hidden', step === 0);
  $('#w-next').dataset.i18n = step === 2 ? 'finish' : 'next';
  $('#w-next').textContent = t($('#w-next').dataset.i18n);
  $('#wizard').classList.remove('hidden');
}
function closeWizard() {
  $('#wizard').classList.add('hidden');
  call('settings', { setupDone: true });
}

/* ---------- wiring ---------- */
buildProfiles();
$$('nav button').forEach((b) => (b.onclick = () => show(b.dataset.page)));
$$('[data-goto]').forEach((b) => (b.onclick = (e) => { e.preventDefault(); show(b.dataset.goto); }));
$$('[data-link]').forEach((a) => (a.onclick = (e) => { e.preventDefault(); call('open-link', a.dataset.link); }));
$$('[data-win]').forEach((b) => (b.onclick = () => call('window', b.dataset.win)));
$$('[data-lang-set]').forEach((b) => (b.onclick = () => call('settings', { lang: b.dataset.langSet })));
$$('[data-wall]').forEach((b) => (b.onclick = () => (b.dataset.wall === 'custom' ? call('browse-wallpaper') : call('settings', { wallpaper: b.dataset.wall }))));
$('#who').onclick = () => show('accounts');
$('#add-offline').onclick = async () => { if (await call('account-offline', $('#offline-name').value)) $('#offline-name').value = ''; };
$$('[data-call]').forEach((b) => (b.onclick = () => call(b.dataset.call)));
$$('[data-setting]').forEach((input) => {
  const commit = () => {
    const v = input.type === 'checkbox' ? input.checked : ['number', 'range'].includes(input.type) ? Number(input.value) : input.value.trim();
    call('settings', { [input.dataset.setting]: v });
  };
  input.addEventListener(input.type === 'range' ? 'input' : 'change', commit);
});
$('#play').onclick = () => {
  if (!state.activeAccount) return show('accounts');
  return call('play');
};
const runInstall = async () => { if (await call('install')) toast(t('installDone'), true); };
$('#install').onclick = runInstall;
$('#w-install').onclick = runInstall;
$('#w-back').onclick = () => wizard(step - 1);
$('#w-next').onclick = () => (step === 2 ? closeWizard() : wizard(step + 1));
$('#w-skip').onclick = closeWizard;
$('#rerun').onclick = () => wizard(0);
$('#export').onclick = async () => { const dir = await call('export-mod'); if (dir) toast(`${t('copied')} ${dir}`, true); };
$('#login').onclick = async () => {
  $('#login').disabled = true;
  const ok = await call('login');
  $('#login').disabled = false;
  $('#device').classList.add('hidden');
  if (ok) toast(t('signedIn'), true);
};
$('#login-cancel').onclick = () => { $('#device').classList.add('hidden'); call('login-cancel'); };
$('#test-java').onclick = async () => { const msg = await call('test-java'); if (msg) toast(msg, true); };

window.mineo.on('state', render);
window.mineo.on('purchase', (name) => { toast(`${t('bought')} ${name}`, true); loadShop(); });
$('#shop-login').onsubmit = async (e) => {
  e.preventDefault();
  if (await call('shop-login', { username: $('#shop-user').value, password: $('#shop-pass').value })) $('#shop-pass').value = '';
};
$('#shop-register').onclick = () => call('shop-register');
$('#shop-logout').onclick = () => call('shop-logout');
$('#shop-refresh').onclick = () => loadShop();
window.mineo.on('device-code', ({ code, url }) => {
  $('#device').classList.remove('hidden');
  $('#code').textContent = code;
  const a = $('#code-url');
  a.textContent = url;
  a.onclick = (e) => { e.preventDefault(); call('open-link', url); };
});
window.mineo.on('progress', ({ label, done, total }) => {
  $$('.progress').forEach((p) => {
    p.classList.remove('hidden');
    p.querySelector('.plabel').textContent = tm(label);
    p.querySelector('.pcount').textContent = total > 1 ? `${done} / ${total}` : '';
    p.querySelector('.bar b').style.width = (total ? (100 * done) / total : 0) + '%';
  });
});
let logText = '';
window.mineo.on('log', (text) => {
  logText = (logText + text).slice(-20000);
  const pre = $('#log');
  pre.textContent = logText;
  pre.scrollTop = pre.scrollHeight;
});
window.mineo.on('exit', (code) => { if (code) { toast(`Minecraft: ${code}`); show('install'); } });

let newsItems;
function renderNews() {
  if (newsItems === undefined) return;
  const box = $('#news');
  if (!Array.isArray(newsItems)) {
    box.replaceChildren(el('div', { className: 'card' }, t('newsFail')));
    return;
  }
  box.replaceChildren(...newsItems.map((n) => {
    const card = el('div', { className: 'card news', dir: 'ltr' }, el('label', { textContent: [n.tag, n.date].filter(Boolean).join(' · ') }), el('h3', { textContent: n.title }), el('p', { textContent: n.text }));
    if (n.link) card.append(el('a', { href: '#', textContent: t('readMore'), onclick: (e) => { e.preventDefault(); call('open-link', n.link); } }));
    return card;
  }));
}

translate();
call('state').then(() => { if (state && !state.settings.setupDone) wizard(0); });
call('news').then((items) => { newsItems = items ?? null; renderNews(); });
