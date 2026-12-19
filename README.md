# ONYX OS

ONYX OS is an Electron-based Windows desktop shell experience with a dark gaming-inspired interface.

## Version 0.2 preview

- Redesigned desktop with live date and clock
- Start menu with app search
- Quick settings panel
- Three persistent accent themes: Blood Red, Solar Sunset and Dark Violet
- Game Center shortcuts for Roblox, Steam and Opera GX
- File Manager shortcuts that open common Windows folders in File Explorer
- Live CPU and memory overview, plus detailed system information
- Secure preload bridge with context isolation and renderer Node integration disabled

## Requirements

- Windows 10 or 11
- Node.js 22 LTS or newer
- npm

## Run locally

```bash
npm install
npm start
```

## Build the Windows installer

```bash
npm run build
```

The installer output will be placed in `dist/`.

## Important

This is a desktop application running on top of Windows, not a replacement operating system or Windows kernel. The current preview does not replace Explorer, change the Windows login screen, or alter startup settings. All folder access uses a fixed allowlist of standard Windows folders; game shortcuts open their normal installed clients or official web pages.
