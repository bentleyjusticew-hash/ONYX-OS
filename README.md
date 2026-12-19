# ONYX OS

ONYX OS is an Electron-based Windows desktop shell concept with a dark gaming-inspired interface.

## Current status

Early foundation build. This is an application running on top of Windows, not a replacement operating system or Windows kernel.

## Requirements

- Windows 10 or 11
- Node.js LTS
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

## Current foundation

- ONYX desktop interface
- Start menu and taskbar
- Clock and date
- Built-in app panels (initial UI)
- Opera GX launch integration when Opera GX is installed in a standard Windows location

## Safety and recovery

The first version runs as a normal desktop application. It does not replace Windows Explorer, change the Windows login screen, or alter startup settings. Optional shell integration will be designed separately with a clear way to return to the normal Windows desktop.
