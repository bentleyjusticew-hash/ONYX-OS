const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("onyx", {
  openOperaGX: () => ipcRenderer.invoke("onyx:open-opera-gx"),
  openDiscord: () => ipcRenderer.invoke("onyx:open-discord"),
  openKnownFolder: (key) => ipcRenderer.invoke("onyx:open-known-folder", key),
  getSystemInfo: () => ipcRenderer.invoke("onyx:get-system-info"),
  launchGame: (game) => ipcRenderer.invoke("onyx:launch-game", game),
  openUrl: (url) => ipcRenderer.invoke("onyx:open-url", url)
});
