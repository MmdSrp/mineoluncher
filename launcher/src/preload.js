'use strict';
const { contextBridge, ipcRenderer } = require('electron');

const CALLS = ['state', 'settings', 'login', 'login-cancel', 'account-select', 'account-remove', 'account-offline', 'browse-jar', 'install', 'play', 'stop', 'news', 'browse-dir', 'browse-java', 'test-java', 'open-dir', 'open-link', 'window', 'export-mod', 'browse-wallpaper', 'wallpaper', 'shop-login', 'shop-logout', 'shop-me', 'shop-buy', 'shop-equip', 'shop-register'];
const EVENTS = ['state', 'progress', 'log', 'device-code', 'exit', 'purchase'];

contextBridge.exposeInMainWorld('mineo', {
  call: (name, arg) => (CALLS.includes(name) ? ipcRenderer.invoke(name, arg) : Promise.reject(new Error('Unknown call'))),
  on: (name, fn) => { if (EVENTS.includes(name)) ipcRenderer.on(name, (_e, data) => fn(data)); },
});
