const { app, BrowserWindow, ipcMain, shell } = require("electron");
const path = require("path");
const fs = require("fs");
const os = require("os");
const { spawn } = require("child_process");

let mainWindow;

function findOperaGX() {
  const candidates = [
    process.env.LOCALAPPDATA && path.join(process.env.LOCALAPPDATA, "Programs", "Opera GX", "launcher.exe"),
    process.env.PROGRAMFILES && path.join(process.env.PROGRAMFILES, "Opera GX", "launcher.exe"),
    process.env["PROGRAMFILES(X86)"] && path.join(process.env["PROGRAMFILES(X86)"], "Opera GX", "launcher.exe")
  ].filter(Boolean);
  return candidates.find((candidate) => fs.existsSync(candidate));
}

function findDiscord() {
  const candidates = [
    process.env.LOCALAPPDATA && path.join(process.env.LOCALAPPDATA, "Discord", "Update.exe"),
    process.env.PROGRAMFILES && path.join(process.env.PROGRAMFILES, "Discord", "Update.exe"),
    process.env["PROGRAMFILES(X86)"] && path.join(process.env["PROGRAMFILES(X86)"], "Discord", "Update.exe")
  ].filter(Boolean);
  return candidates.find((candidate) => fs.existsSync(candidate));
}

function getKnownFolders() {
  return {
    home: app.getPath("home"),
    desktop: app.getPath("desktop"),
    documents: app.getPath("documents"),
    downloads: app.getPath("downloads"),
    pictures: app.getPath("pictures"),
    music: app.getPath("music"),
    videos: app.getPath("videos")
  };
}

function cpuSnapshot() {
  const cpus = os.cpus();
  let idle = 0;
  let total = 0;
  for (const cpu of cpus) {
    for (const value of Object.values(cpu.times)) total += value;
    idle += cpu.times.idle;
  }
  return { idle, total };
}
let previousCpu = cpuSnapshot();

function getSystemInfo() {
  const currentCpu = cpuSnapshot();
  const idleDelta = currentCpu.idle - previousCpu.idle;
  const totalDelta = currentCpu.total - previousCpu.total;
  previousCpu = currentCpu;
  const cpuPercent = totalDelta > 0 ? Math.max(0, Math.min(100, (1 - idleDelta / totalDelta) * 100)) : 0;
  const totalMemory = os.totalmem();
  const freeMemory = os.freemem();
  return {
    cpuPercent: Math.round(cpuPercent),
    memoryTotal: totalMemory,
    memoryUsed: totalMemory - freeMemory,
    memoryPercent: Math.round(((totalMemory - freeMemory) / totalMemory) * 100),
    platform: process.platform,
    osRelease: os.release(),
    architecture: os.arch(),
    uptime: os.uptime(),
    hostname: os.hostname(),
    cpuName: os.cpus()[0]?.model || "Unknown CPU",
    cpuCores: os.cpus().length
  };
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1440,
    height: 900,
    minWidth: 900,
    minHeight: 600,
    backgroundColor: "#08090d",
    autoHideMenuBar: true,
    title: "ONYX OS",
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });
  mainWindow.loadFile(path.join(__dirname, "index.html"));
}

app.whenReady().then(() => {
  app.setAppUserModelId("com.onyx.os");
  createWindow();
  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});

ipcMain.handle("onyx:open-opera-gx", async () => {
  if (process.platform !== "win32") return { ok: false, message: "Opera GX integration is configured for Windows." };
  const operaPath = findOperaGX();
  if (!operaPath) return { ok: false, message: "Opera GX was not found in its usual install locations." };
  try {
    const child = spawn(operaPath, ["--new-window"], { detached: true, stdio: "ignore" });
    child.unref();
    return { ok: true };
  } catch {
    return { ok: false, message: "Could not start Opera GX." };
  }
});

ipcMain.handle("onyx:open-discord", async () => {
  try {
    if (process.platform === "win32") {
      const discordPath = findDiscord();
      if (discordPath) {
        const child = spawn(discordPath, ["--processStart", "Discord.exe"], { detached: true, stdio: "ignore" });
        child.unref();
        return { ok: true };
      }
    }
    await shell.openExternal("discord://");
    return { ok: true };
  } catch {
    return { ok: false, message: "Discord could not be opened. Install Discord and try again." };
  }
});

ipcMain.handle("onyx:open-known-folder", async (_event, key) => {
  const folders = getKnownFolders();
  if (typeof key !== "string" || !Object.hasOwn(folders, key)) return { ok: false, message: "That folder is not available." };
  const target = folders[key];
  if (!fs.existsSync(target)) return { ok: false, message: "That folder does not exist on this PC." };
  const error = await shell.openPath(target);
  return error ? { ok: false, message: error } : { ok: true };
});

ipcMain.handle("onyx:get-system-info", async () => getSystemInfo());

ipcMain.handle("onyx:launch-game", async (_event, game) => {
  const targets = {
    steam: "steam://open/main",
    roblox: "https://www.roblox.com/home"
  };
  if (typeof game !== "string" || !Object.hasOwn(targets, game)) return { ok: false, message: "Unknown game shortcut." };
  try {
    await shell.openExternal(targets[game]);
    return { ok: true };
  } catch {
    return { ok: false, message: "Could not open that game shortcut." };
  }
});

ipcMain.handle("onyx:open-url", async (_event, value) => {
  try {
    const url = new URL(value);
    if (!["https:", "http:"].includes(url.protocol)) return { ok: false, message: "Only web links are supported." };
    await shell.openExternal(url.toString());
    return { ok: true };
  } catch {
    return { ok: false, message: "That link could not be opened." };
  }
});
