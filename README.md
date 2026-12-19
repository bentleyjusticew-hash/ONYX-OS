# ONYX OS

ONYX OS is a custom desktop environment prototype. Version 0.3 continues the Windows desktop prototype while adding cross-platform packaging groundwork for a future Linux-based standalone OS.

## Version 0.3 preview

- Discord launch shortcut in the desktop, Start menu, dock and Game Center
- Game Center shortcuts for Roblox, Steam, Discord and Opera GX
- Live CPU and memory overview and system details
- Start menu app search, quick settings and persistent accent themes
- Safe preload bridge with context isolation and renderer Node integration disabled
- Linux AppImage and Debian package build targets
- Windows NSIS installer target

## Roadmap toward a standalone OS

The long-term plan is a Linux-based ONYX operating system that boots directly on supported hardware, with its own desktop, installer, update system, settings, networking, audio, file manager and software center. This repository is not yet a bootable operating system.

Planned milestones:
1. Complete the desktop environment and app management experience.
2. Create a Linux live image and installer based on a supported Linux distribution.
3. Test graphics, Wi-Fi, audio, sleep, storage and input support on target hardware.
4. Integrate a curated software center and supported gaming stack.
5. Add safe system updates, recovery tools and first-run setup.

## Default app intentions

- Discord for chat and voice
- Steam for games and game updates
- Opera GX as the preferred browser
- File Manager, Settings, System Monitor, Game Center and ONYX AI

Apps such as Discord, Steam and Opera GX must be installed for their launch shortcuts to work. A future OS image can bundle supported applications or offer them during first-run setup, subject to each app's Linux support and distribution terms.

## Requirements

- Windows 10 or 11 for the current Windows preview
- Node.js 22 LTS or newer
- npm

## Run locally

```bash
npm install
npm start
```

## Build

Windows installer:
```bash
npm run build
```

Linux AppImage and Debian package:
```bash
npm run build:linux
```

Build output is placed in `dist/`.

## Safety and architecture

The current preview is an Electron application running on the host operating system. It does not replace Windows, modify the Windows login screen, install drivers, or change startup settings. File access is limited to an allowlist of standard folders. Game shortcuts open normal clients or official services. The planned standalone ONYX OS will require a separate Linux distribution/image and hardware testing.
