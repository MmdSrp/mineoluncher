'use strict';
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');

/** Split a user-typed argument string, honouring double quotes. */
function splitArgs(text) {
  return (String(text || '').match(/(?:[^\s"]+|"[^"]*")+/g) || []).map((a) => a.replace(/"/g, ''));
}

function buildArgs({ installed, account, settings }) {
  const values = {
    auth_player_name: account.name,
    version_name: installed.versionName,
    game_directory: installed.dirs.game,
    assets_root: installed.dirs.assets,
    assets_index_name: installed.assetIndex,
    auth_uuid: account.uuid,
    auth_access_token: account.accessToken,
    user_properties: '{}',
    user_type: account.offline ? 'legacy' : 'msa',
  };
  const game = installed.argumentTemplate.split(' ').map((a) => a.replace(/\$\{(\w+)\}/g, (m, k) => (k in values ? values[k] : m)));
  const ram = Math.round(settings.ramMb);
  const args = [
    `-Xms${Math.min(512, ram)}M`, `-Xmx${ram}M`,
    // Short, predictable G1 pauses: fewer frame hitches.
    '-XX:+UseG1GC', '-XX:+UnlockExperimentalVMOptions', '-XX:MaxGCPauseMillis=30', '-XX:G1NewSizePercent=20',
    `-Djava.library.path=${installed.dirs.natives}`,
    '-Dfml.ignoreInvalidMinecraftCertificates=true',
    '-Dlog4j2.formatMsgNoLookups=true',
  ];
  if (installed.logArgument) args.push(installed.logArgument);
  args.push(...splitArgs(settings.jvmArgs), '-cp', installed.classpath.join(path.delimiter), installed.mainClass, ...game);
  args.push('--width', String(settings.width), '--height', String(settings.height));
  if (settings.fullscreen) args.push('--fullscreen');
  if (settings.server) {
    const [host, port] = settings.server.split(':');
    args.push('--server', host, '--port', port || '25565');
  }
  args.push(...splitArgs(settings.gameArgs));
  return args;
}

/** Tell the in-game client which configuration profile to load. */
function writeActiveProfile(gameDir, profile) {
  const dir = path.join(gameDir, 'config', 'mineo');
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, 'active.txt'), profile + '\n');
}

function launch({ javaPath, args, gameDir, onLog, onExit }) {
  const child = spawn(javaPath, args, { cwd: gameDir });
  const forward = (data) => onLog(String(data));
  child.stdout.on('data', forward);
  child.stderr.on('data', forward);
  return new Promise((resolve, reject) => {
    child.once('error', (e) => reject(new Error('Could not start Java: ' + e.message)));
    child.once('spawn', () => resolve(child));
    child.once('exit', (code) => onExit(code));
  });
}

module.exports = { splitArgs, buildArgs, writeActiveProfile, launch };
