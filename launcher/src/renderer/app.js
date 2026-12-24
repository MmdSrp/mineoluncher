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
  const t = $('#toast');
  t.textContent = text;
  t.className = 'show' + (good ? ' good' : '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => (t.className = ''), 6000);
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
}

function render(next) {
  state = next;
  const s = state.settings;
  $$('.profile').forEach((b) => {
    const on = b.dataset.id === s.profile;
    b.classList.toggle('selected', on);
    b.setAttribute('aria-checked', on);
  });
  $('input[type=range]').max = Math.min(16384, state.totalRamMb - 1024);
  $$('[data-setting]').forEach((input) => {
    if (input === document.activeElement && input.type !== 'range') return;
    if (input.type === 'checkbox') input.checked = s[input.dataset.setting];
    else input.value = s[input.dataset.setting];
  });
  document.body.classList.toggle('still', s.reduceMotion);
  const ram = (s.ramMb / 1024).toFixed(2).replace(/\.?0+$/, '') + ' GB';
  $('#ramv').textContent = ram;
  $('#s-ram').textContent = ram;
  $('#s-server').textContent = s.server || 'Main menu';

  const active = state.accounts.find((a) => a.uuid === state.activeAccount);
  $('#who span').textContent = active ? active.name : 'Not signed in';
  const status = state.running ? 'Running' : state.busy ? 'Working' : !state.clientBundled ? 'Client not built' : state.installed ? 'Installed' : 'Not installed';
  $('#s-status').textContent = status;
  $('#i-status').textContent = status;
  const play = $('#play');
  play.textContent = state.running ? 'RUNNING' : state.busy ? 'WAIT' : active ? 'PLAY' : 'SIGN IN';
  play.disabled = state.running || state.busy;
  $('#install').disabled = state.busy || state.running;
  $('#install').textContent = state.installed ? 'Repair' : 'Install';
  $('#stop').classList.toggle('hidden', !state.running);

  $('#no-account').classList.toggle('hidden', state.accounts.length > 0);
  const list = $('#accounts');
  list.replaceChildren(...state.accounts.map((a) => {
    const on = a.uuid === state.activeAccount;
    const face = el('canvas', { width: 8, height: 8, style: 'width:32px;height:32px' });
    drawIcon(face, 'head');
    return el('div', { className: 'card account' + (on ? ' active' : '') }, face, el('strong', { textContent: a.name }),
      el('button', { className: 'mc', textContent: on ? 'Selected' : 'Select', disabled: on, onclick: () => call('account-select', a.uuid) }),
      el('button', { className: 'mc red', textContent: 'Remove', onclick: () => call('account-remove', a.uuid) }));
  }));
}

/* ---------- original pixel art, drawn at runtime ---------- */
const ICONS = {
  sword: ['......bb', '.....bwb', '....bwb.', '.g.bwb..', '..gwb...', '..bg....', '.p..g...', 'p.......'],
  head: ['hhhhhhhh', 'hhhhhhhh', 'hsssssSh', 'ssssssss', 'swbsSbws', 'sssSSsss', 'ssmmmmss', 'ssssssss'],
  chest: ['........', '.pppppp.', 'pggggggp', 'pppyyppp', 'pggyyggp', 'pggggggp', 'pppppppp', '........'],
  gear: ['...ww...', '.w.ww.w.', '..wwww..', 'www..www', 'www..www', '..wwww..', '.w.ww.w.', '...ww...'],
  bed: ['........', '........', 'ww......', 'wwrrrrrr', 'wwrrrrrr', 'gggggggg', 'g......g', '........'],
  bolt: ['....yy..', '...yy...', '..yy....', '.yyyyy..', '...yy...', '..yy....', '.yy.....', 'yy......'],
  book: ['.pppppp.', '.pbbbbw.', '.pbwwbw.', '.pbbbbw.', '.pbwwbw.', '.pbbbbw.', '.pwwwww.', '.pppppp.'],
};
const PALETTE = { b: '#4aa3ff', w: '#e8ecf8', g: '#8a5a32', p: '#5a3520', y: '#ffd23f', r: '#d84a4a', h: '#4a2f1b', s: '#d9a066', S: '#b97f4a', m: '#7a4a2a' };

function drawIcon(canvas, name) {
  canvas.width = canvas.height = 8;
  const c = canvas.getContext('2d');
  ICONS[name].forEach((row, y) => [...row.slice(0, 8)].forEach((ch, x) => {
    if (PALETTE[ch]) { c.fillStyle = PALETTE[ch]; c.fillRect(x, y, 1, 1); }
  }));
}

/** Night-time BedWars map: two islands, a wool bridge, a diamond island. */
function drawScene() {
  const c = $('#scene').getContext('2d');
  let seed = 11;
  const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  const px = (x, y, w, h, color) => { c.fillStyle = color; c.fillRect(x, y, w, h); };
  ['#100d2a', '#161240', '#1e1a55', '#292468', '#2d3776', '#28507c', '#226a7e'].forEach((col, i) => px(0, i * 15, 300, 15, col));
  for (let i = 0; i < 110; i++) px(rnd() * 300 | 0, rnd() * 70 | 0, 1, 1, rnd() > 0.85 ? '#ffffff' : '#7d82c4');
  px(262, 9, 12, 12, '#f4f1d0'); px(265, 12, 3, 3, '#d2cfa6'); px(269, 16, 3, 2, '#d2cfa6');
  // clouds
  [[92, 14, 34], [180, 30, 26], [30, 40, 22]].forEach(([x, y, w]) => { px(x, y, w, 4, '#ffffff14'); px(x + 5, y - 3, w - 12, 3, '#ffffff14'); });
  const block = (x, y, s, base, light, dark) => {
    px(x, y, s, s, base);
    for (let i = 0; i < s; i++) px(x + (rnd() * s | 0), y + (rnd() * s | 0), 1, 1, rnd() > 0.5 ? light : dark);
    px(x, y + s - 1, s, 1, '#00000030'); px(x + s - 1, y, 1, s, '#00000030');
  };
  const island = (x, y, s, widths, top) => widths.forEach((n, row) => {
    for (let i = 0; i < n; i++) {
      const bx = x + Math.floor((widths[0] - n) / 2) * s + i * s;
      const by = y + row * s;
      if (row < 2) block(bx, by, s, '#7a5232', '#966a42', '#59391f');
      else block(bx, by, s, '#666c7a', '#80879a', '#4a4f5c');
      if (row === 0) { px(bx, by, s, 2, top); px(bx + (rnd() * (s - 1) | 0), by + 2, 1, 1, top); }
    }
  });
  const tree = (x, y) => { px(x + 4, y - 9, 3, 9, '#4d3320'); px(x - 1, y - 16, 13, 7, '#2f7d3a'); px(x + 2, y - 20, 7, 4, '#3b9446'); px(x + 1, y - 14, 2, 2, '#4fae48'); };
  // distant islands
  c.globalAlpha = 0.45;
  island(112, 46, 4, [8, 6, 4, 2], '#4fae48'); island(212, 40, 4, [7, 5, 3], '#4fae48');
  c.globalAlpha = 1;
  island(4, 68, 8, [10, 10, 8, 6], '#57b84c');
  island(212, 64, 8, [11, 11, 9, 7, 3], '#57b84c');
  tree(10, 68); tree(280, 64);
  // wool bridge being built
  for (let i = 0; i < 8; i++) block(84 + i * 7, 68, 7, '#3f74d8', '#6f9cf0', '#2e58a8');
  // bed with blanket, pillow, legs
  px(236, 57, 17, 4, '#c23b3b'); px(236, 57, 17, 1, '#e25757'); px(253, 56, 7, 5, '#e9e9ee'); px(236, 61, 24, 1, '#8a5a32'); px(236, 62, 2, 2, '#6b4426'); px(258, 62, 2, 2, '#6b4426');
  // wool defence around the bed
  [[228, 56], [264, 56]].forEach(([x, y]) => block(x, y, 8, '#c94f4f', '#e06a6a', '#a03a3a'));
  // bridging player: head, body, legs, sword
  px(130, 49, 8, 8, '#d9a066'); px(130, 49, 8, 3, '#4a2f1b'); px(135, 53, 2, 1, '#22243a'); px(131, 57, 6, 7, '#8b4fd6'); px(137, 58, 3, 2, '#d9a066'); px(131, 64, 2, 4, '#2a3560'); px(135, 64, 2, 4, '#2a3560');
  for (let i = 0; i < 7; i++) px(140 + i, 57 - i, 2, 2, '#7fe3ee');
  px(139, 56, 2, 2, '#8a5a32'); px(141, 59, 2, 2, '#8a5a32');
  // diamond sparkle over the right base
  [[222, 46], [272, 40], [160, 36]].forEach(([x, y]) => { px(x, y - 1, 1, 3, '#9ff4ff'); px(x - 1, y, 3, 1, '#9ff4ff'); });
}

/** Seeded noise tiles used as block textures behind the sidebar and buttons. */
function makeTexture(name, alpha) {
  const cv = el('canvas', { width: 16, height: 16 });
  const c = cv.getContext('2d');
  let seed = 3;
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    seed = (seed * 48271) % 2147483647;
    const v = seed % 5;
    c.fillStyle = v < 2 ? `rgba(0,0,0,${alpha * (2 - v)})` : `rgba(255,255,255,${(alpha * (v - 2)) / 3})`;
    c.fillRect(x, y, 1, 1);
  }
  document.documentElement.style.setProperty(name, `url(${cv.toDataURL()})`);
}

const LOADOUTS = [
  { id: 'BedWars', icon: 'bed', color: 'red', text: 'Resource counter, armor status and keystrokes. Built for long team fights.' },
  { id: 'PvP', icon: 'sword', color: 'blue', text: 'Compact CPS, keys and potion timers with a dot crosshair for duels.' },
  { id: 'Performance', icon: 'bolt', color: 'green', text: 'Minimal HUD, fewer particles, no clouds, shorter view distance.' },
];

function buildProfiles() {
  $('#profiles').replaceChildren(...LOADOUTS.map((l) => {
    const icon = el('canvas');
    drawIcon(icon, l.icon);
    const b = el('button', { className: 'card profile ' + l.color, type: 'button', onclick: () => call('settings', { profile: l.id }) },
      el('span', { className: 'ptitle' }, icon, el('strong', { textContent: l.id })), el('span', { className: 'muted', textContent: l.text }));
    b.dataset.id = l.id;
    b.setAttribute('role', 'radio');
    return b;
  }));
}

/* ---------- wiring ---------- */
$$('canvas[data-icon]').forEach((c) => drawIcon(c, c.dataset.icon));
drawScene();
buildProfiles();
makeTexture('--noise', 0.09);
$$('nav button').forEach((b) => (b.onclick = () => show(b.dataset.page)));
$('#who').onclick = () => show('accounts');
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
$('#install').onclick = async () => { if (await call('install')) toast('Installation complete', true); };
$('#login').onclick = async () => {
  $('#login').disabled = true;
  const ok = await call('login');
  $('#login').disabled = false;
  $('#device').classList.add('hidden');
  if (ok) toast('Signed in', true);
};
$('#login-cancel').onclick = () => { $('#device').classList.add('hidden'); call('login-cancel'); };
$('#test-java').onclick = async () => { const msg = await call('test-java'); if (msg) toast(msg, true); };

window.mineo.on('state', render);
window.mineo.on('device-code', ({ code, url }) => {
  $('#device').classList.remove('hidden');
  $('#code').textContent = code;
  const a = $('#code-url');
  a.textContent = url;
  a.onclick = (e) => { e.preventDefault(); call('open-link', url); };
});
window.mineo.on('progress', ({ label, done, total }) => {
  $('#progress').classList.remove('hidden');
  $('#plabel').textContent = label;
  $('#pcount').textContent = total > 1 ? `${done} / ${total}` : '';
  $('#pbar').style.width = (total ? (100 * done) / total : 0) + '%';
});
let log = '';
window.mineo.on('log', (text) => {
  log = (log + text).slice(-20000);
  const pre = $('#log');
  pre.textContent = log;
  pre.scrollTop = pre.scrollHeight;
});
window.mineo.on('exit', (code) => { if (code) toast(`Minecraft stopped with code ${code}. The log is under Installation.`); });

async function loadNews() {
  const items = await call('news');
  const box = $('#news');
  if (!Array.isArray(items)) {
    box.replaceChildren(el('div', { className: 'card' }, 'Minecraft news could not be loaded. Check your connection and reopen the launcher.'));
    return;
  }
  box.replaceChildren(...items.map((n) => {
    const card = el('div', { className: 'card news' }, el('label', { textContent: [n.tag, n.date].filter(Boolean).join(' · ') }), el('h3', { textContent: n.title }), el('p', { textContent: n.text }));
    if (n.link) card.append(el('a', { href: '#', textContent: 'Read more', onclick: (e) => { e.preventDefault(); call('open-link', n.link); } }));
    return card;
  }));
}

call('state').then(() => setTimeout(() => $('#splash').classList.add('done'), 1000));
loadNews();
