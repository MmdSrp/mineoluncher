'use strict';
const { contextBridge, ipcRenderer } = require('electron');

const CALLS = ['state', 'settings', 'login', 'login-cancel', 'account-select', 'account-remove', 'install', 'play', 'stop', 'news', 'browse-dir', 'browse-java', 'test-java', 'open-dir', 'open-link'];
const EVENTS = ['state', 'progress', 'log', 'device-code', 'exit'];

contextBridge.exposeInMainWorld('mineo', {
  call: (name, arg) => (CALLS.includes(name) ? ipcRenderer.invoke(name, arg) : Promise.reject(new Error('Unknown call'))),
  on: (name, fn) => { if (EVENTS.includes(name)) ipcRenderer.on(name, (_e, data) => fn(data)); },
});
