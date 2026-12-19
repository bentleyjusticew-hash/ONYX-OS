# ONYX OS

ONYX OS is becoming a standalone Linux operating system. The project now includes a Debian-based live-image build alongside the earlier Electron desktop prototype.

## Linux OS foundation

The standalone system is based on **Debian GNU/Linux 13 (Trixie), amd64**, with a customized XFCE desktop as the first desktop foundation. This gives ONYX a real Linux kernel, boot process, hardware/driver stack, package management and desktop session without having to write an entire kernel from scratch.

The live image configuration is in `config/`:

- `config/auto/config` — live-build image configuration and hybrid ISO boot settings.
- `config/package-lists/onyx-desktop.list.chroot` — desktop, networking, audio, firmware, utilities and gaming packages.
- `config/includes.chroot/` — default desktop shortcuts and welcome entry.
- `config/hooks/live/` — first-boot desktop defaults and ONYX branding.

The initial image uses XFCE with a dark theme as a dependable base. The next stage is replacing more of the stock desktop experience with a dedicated ONYX shell, custom login/boot artwork, first-run setup, software center and update/recovery UI.

## Build the bootable ISO

GitHub Actions builds the live ISO automatically when Linux image configuration changes, or you can start it manually:

1. Open the [Actions page](https://github.com/bentleyjusticew-hash/ONYX-OS/actions).
2. Select **Build ONYX OS Live ISO**.
3. Choose **Run workflow**.
4. When the workflow succeeds, open its run and download the **ONYX-OS-Live-ISO** artifact.

The workflow should produce `live-image-amd64.hybrid.iso` plus a SHA-256 checksum. This is a bootable live-system preview, not yet a polished production installer. Test it from a USB in live mode first; do not replace an existing operating system or repartition a drive based on this early build.

You can also build on a Debian-based amd64 machine with `live-build`, `debootstrap`, `squashfs-tools` and `xorriso` installed:

```bash
chmod +x config/auto/config config/hooks/live/*.hook.chroot
sudo lb clean --purge
sudo lb config
sudo lb build
```

## Included software foundation

The live image is configured with XFCE, LightDM, Xorg, NetworkManager, PipeWire audio, Bluetooth tools, common firmware, Firefox ESR, Thunar, terminal and archive tools, GParted, Timeshift, Flatpak, Steam installer, GameMode and MangoHud.

Discord and Opera GX are intended default ONYX apps, but their proprietary Linux packages are not silently bundled from unofficial sources. They will be integrated through verified official packages or the ONYX software center in a later milestone. Steam availability depends on Debian's non-free repository and compatible graphics drivers.

## Roadmap

1. **Bootable Linux base** — Debian live ISO, XFCE session, firmware and core desktop apps.
2. **ONYX desktop** — custom shell, taskbar/dock, application launcher, notifications, settings and themes.
3. **First-run setup** — user creation, network setup, display/audio checks and hardware detection.
4. **Software center** — verified app sources, updates, Discord, Steam, Opera GX and other supported apps.
5. **Installer and recovery** — guided installation, restore points, recovery tools and safe update handling.
6. **Gaming support** — Steam/Proton, controller support, Game Mode, GPU selection and performance controls.
7. **Hardware validation** — test graphics, Wi-Fi, audio, suspend, battery, brightness and input on real PCs, including older NVIDIA Optimus laptops.

## Earlier Electron preview

The `src/` folder remains the ONYX desktop prototype for Windows and Linux. It is useful for UI development, but it is not the standalone OS and does not replace the host operating system.

Run it with Node.js 22 LTS or newer:

```bash
npm install
npm start
```

Build desktop-app packages:

```bash
npm run build       # Windows installer
npm run build:linux # Linux AppImage and Debian package
```

## Safety and status

The live ISO is an early development image. Hardware compatibility is not guaranteed. NVIDIA hybrid graphics, Wi-Fi, sleep/wake and installation need testing on target hardware. Back up important files before any OS installation. Keep your existing Windows installation until ONYX has been tested thoroughly and a recovery plan is ready.
