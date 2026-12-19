const { app, BrowserWindow, ipcMain, shell } = require("electron");
const path = require("path");
const fs = require("fs");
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
  if (process.platform !== "win32") {
    return { ok: false, message: "Opera GX integration is currently configured for Windows." };
  }

  const operaPath = findOperaGX();
  if (!operaPath) {
    return { ok: false, message: "Opera GX was not found in its usual install locations. Install Opera GX, then try again." };
  }

  try {
    const child = spawn(operaPath, ["--new-window"], {
      detached: true,
      stdio: "ignore"
    });
    child.unref();
    return { ok: true };
  } catch {
    return { ok: false, message: "Could not start Opera GX." };
  }
});

ipcMain.handle("onyx:open-url", async (_event, value) => {
  try {
    const url = new URL(value);
    if (!["https:", "http:"].includes(url.protocol)) {
      return { ok: false, message: "Only web links are supported." };
    }
    await shell.openExternal(url.toString());
    return { ok: true };
  } catch {
    return { ok: false, message: "That link could not be opened." };
  }
});
