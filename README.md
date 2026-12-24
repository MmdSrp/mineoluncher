# Mineo Launcher

A Windows launcher and a Forge 1.8.9 client mod for BedWars and PvP. Client-side quality-of-life features only: no combat automation, no server exploits.

## Status (read this first)
| Part | State |
|---|---|
| Launcher UI, settings, account storage | Run and screenshotted on Linux under Electron |
| Download, verify, repair, launch logic | Automated tests against a local stand-in server that starts a real Java process |
| Microsoft sign-in chain | Automated tests against a stand-in server. Not tried against Microsoft |
| Client menu, HUD, profiles, title screen (`client/src/core`) | Automated tests and Java2D previews |
| Forge layer (`client/src/main`) and Gradle build | **Never compiled or run.** Expect to fix some errors on the first build |
| Windows installer, real Minecraft launch, in-game behaviour | **Not tested** |

## 1. Build everything on GitHub (easiest)
1. Create a GitHub repository and push this folder to it.
2. Open **Actions**, then **Build Mineo** (it also runs on each push).
3. Download the `MineoLauncher-Setup` artifact and run the installer. It already contains the client jar.

If the `client` job fails, the log names the file and line. That is the first place to expect problems.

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

## 4. In game
| Key | Action |
|---|---|
| Right Shift | Mineo menu (also on the title screen) |
| C (hold) | Zoom |
| Sprint / Sneak key | Toggles, when enabled under Movement |

Profiles (BedWars, PvP, Performance) are saved in `config/mineo/` inside the game folder. The Performance tab overrides Minecraft's video options each time the game starts. Check each server's mod rules before playing.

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

Minecraft is a trademark of Mojang. This project is not affiliated with Mojang or Microsoft, ships no game files, and needs an account that owns the game. Fonts: Jersey 15 (SIL OFL).
