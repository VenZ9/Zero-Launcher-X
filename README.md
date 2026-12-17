<div align="center">
  <img src="docs/assets/readme-banner.svg" alt="Zero Launcher X — Minecraft: Java Edition on Android" width="100%">
  <br>
  <strong>Your Minecraft instances, friends and worlds — together on Android.</strong>
  <br><br>
  <a href="#getting-started">Getting started</a> ·
  <a href="#features">Features</a> ·
  <a href="#build-information">Build information</a> ·
  <a href="#licence--credits">Licence &amp; credits</a>
</div>

<br>

Zero Launcher X is a Minecraft: Java Edition launcher built for phones. It brings instance management, touch controls, content and multiplayer tools into one landscape interface, wrapped in an Obsidian / Electric Violet design.

> **Version 1.1** · Android 8.0 or later · ARM64 device

---

## At a glance

| | |
| --- | --- |
| **Your instances** | Create separate profiles for different Minecraft versions, loaders, Java runtimes and renderer settings. Loader options include Fabric, Quilt, Forge and NeoForge. |
| **Mods & packs** | Browse Modrinth and CurseForge for mods, modpacks, resource packs and shaders, or manage your own files. |
| **Made for touch** | Adjust the on-screen controls, use the virtual mouse, or connect a keyboard, mouse or gamepad. |
| **Accounts** | Microsoft, Ely.by, custom authentication and offline accounts are available. |
| **Game tools** | Manage worlds and backups, record gameplay, check logs and tune graphics from the launcher. |
| **Appearance & presence** | Personalize profiles and account appearance, and use the optional Discord Rich Presence integration. |
| **Servers & friends** | Browse server cards and join with your selected instance; the friends hub adds chat, invites and world sharing. |

## Features

### Memory presets
The instance editor offers tuned memory presets, including **Maximum Performance (4GB)** and **Balanced Performance (6GB)**; an 8 GB preset is deliberately not offered, and the fine-tune slider still reaches the device limit.

### Zero look
Obsidian surfaces, electric-violet accents, and a planet-ring logo. The home screen pairs the active instance card with a feature-cards grid, a create-profile bar, and a five-slot bottom dock.

### And from the CS Launcher X base
Instance management with isolated game directories, Modrinth/CurseForge content browsing, touch controls with a pack marketplace, world management and backups, Microsoft/Ely.by/custom/offline accounts, gameplay recording, Discord Rich Presence, server directory, and the friends hub with chat, invites and world hosting.

## Getting started

1. Install the APK from the latest successful Actions run (artifact) or a release.
2. Sign in with Microsoft (or add a local/Ely.by account) and create an instance.
3. Press **Play**.

Some features need internet access or extra downloads (game files, Java runtimes, renderer components).

## Build information

| | |
| --- | --- |
| **Toolchain** | JDK 17 · Android SDK 34 · NDK 26.3.11579264 · CMake 3.22.1 · Gradle wrapper |
| **CI** | `.github/workflows/android.yml` builds a debug-signed APK on every push to `main` and uploads the `ZeroLauncherX-debug-apk` artifact. No secrets are required. |
| **Local** | `./gradlew :app:assembleDebug` after writing `sdk.dir` into `local.properties`. |

## Licence & credits

Zero Launcher X is licensed under the **GNU General Public License v3.0**; see [LICENSE](LICENSE) and [LICENSE-NOTICE.md](LICENSE-NOTICE.md).

Built on **CS Launcher X** by Craft Studio Team, with the design direction of **Zero Launcher**, itself standing on the work of **PojavLauncher** and **Amethyst**. Renderer binaries and other bundled third-party components keep their upstream licences and notices.
