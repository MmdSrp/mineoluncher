# Mineo Launcher

A Windows launcher and a Forge 1.8.9 client mod for BedWars and PvP. Client-side quality-of-life features only: no combat automation, no server exploits.

## Status (read this first)
| Part | State |
|---|---|
| Launcher: setup wizard, Install, Launch, Persian/English, window buttons | Driven in the real Electron window on Linux (`npm run test:window`), with a local stand-in for Mojang/Forge and a tiny Java program as the game |
| Download, verify, repair, mirrors, launch logic | Automated tests (`npm test`) |
| Store: website, purchase, launcher page | Tested with real PHP and a **fake** bank (`node website/test/run.js`, `npm run test:window`). Real Zarinpal is **not tested** |
| Capes in game | Loader tested; the Forge drawing code is **not compiled or tested** |
| Setup.exe (install / update / repair / uninstall) | Builds; **not run on Windows** |
| Microsoft sign-in chain | Tested against a stand-in server only |
| Client menu, HUD, profiles, title screen (`client/src/core`) | Automated tests and Java2D previews |
| Forge layer (`client/src/main`) and Gradle build | **Not yet compiled successfully** |
| Real Minecraft launch, in-game behaviour, Windows run | **Not tested** |

If the client jar is not bundled, the launcher installs and starts plain Forge 1.8.9 and says so.

## 1. Build everything on GitHub (easiest)
1. Create a GitHub repository and push this folder to it.
2. Open **Actions**, then **Build Mineo** (it also runs on each push).
3. Download the `MineoLauncher-Setup` artifact and run the installer. It already contains the client jar.

If the `client` job fails, the run page shows the error under **Annotations** and the full log is in the `gradle-log` artifact. The installer is still built, named `...WITHOUT-client`; you can point it at a jar under Game > Client mod jar.

## 2. Build on your own PC
Needs Node 22, JDK 8 and JDK 17, and Gradle 7.6.

```bat
:: client (run with JAVA_HOME set to JDK 17)
gradle -p client build
copy client\build\libs\mineo-client.jar launcher\resources\

:: launcher
cd launcher
npm ci
npm test
npm start          :: run from source
npm run dist       :: installer in launcher\dist
```

## 3. Set up Microsoft sign-in (required once)
Microsoft only lets registered apps sign in to Minecraft.
1. In the Azure portal open **App registrations > New registration**. Choose personal Microsoft accounts.
2. Under **Authentication**, enable **Allow public client flows**. No secret is needed.
3. Apply for Minecraft API access at https://aka.ms/mce-reviewappid . Until it is approved, sign-in fails at the Minecraft step.
4. Paste the **Application (client) ID** into the launcher under Settings.

Refresh tokens are encrypted with Electron `safeStorage` (Windows DPAPI). Passwords never reach the launcher.

### Offline profiles
After one Microsoft sign-in with an account that owns Minecraft, you can add offline profiles for singleplayer, LAN and offline-mode servers. Without that sign-in they stay locked.

## 4. In game
| Key | Action |
|---|---|
| Right Shift | Mineo menu (also on the title screen) |
| C (hold) | Zoom |
| Sprint / Sneak key | Toggles, when enabled under Movement |

Profiles (BedWars, PvP, Performance) are saved in `config/mineo/` inside the game folder. The Performance tab overrides Minecraft's video options each time the game starts. Check each server's mod rules before playing.

## Cosmetics store (`website/`)
1. Upload `website/` to a PHP 8 host with HTTPS (needs `pdo_sqlite` and `curl`). Point the domain at `website/public`.
2. Copy `config.sample.php` to `config.php`; set `base_url` and your Zarinpal `merchant_id`. Keep `sandbox => true` until a test purchase works, then set it to `false`.
3. Make `data/` writable and check that `https://yoursite/../data/` is not reachable from the web.
4. Put the address in `launcher/src/core/site.js` before building (or players type it on the Store page).

A website account is only for cosmetics; it does not replace a Minecraft account.

**Before you charge money:** Mojang's Usage Guidelines do not allow selling capes or paid in-game unlocks in mods
(https://www.minecraft.net/en-us/usage-guidelines). Setting every `price` to 0 keeps the store free.

## Not included
- 1.7-style block-hit and swing animations, and hurt-camera changes (these need mixins)
- Capes or cosmetics that other players can see (needs a server). The halo is visible only to you
- Custom Minecraft loading screen; the launcher has its own
- OptiFine. You can drop a compatible jar into `mods/1.8.9` yourself
- Code signing: Windows SmartScreen will warn about the unsigned installer

## Source layout
```
launcher/src/core     auth, install, java, launch, settings store
launcher/src/main.js  Electron process and IPC
launcher/src/renderer interface
client/src/core       menu, HUD, profiles, title screen (no Minecraft imports)
client/src/main       Forge adapter
```

Minecraft is a trademark of Mojang. This project is not affiliated with Mojang or Microsoft, ships no game files, and needs an account that owns the game. Fonts: Inter and Vazirmatn (SIL OFL). The bundled wallpapers are shader screenshots supplied by the project owner; confirm you may redistribute them before publishing.
