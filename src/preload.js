const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("onyx", {
  openOperaGX: () => ipcRenderer.invoke("onyx:open-opera-gx"),
  openUrl: (url) => ipcRenderer.invoke("onyx:open-url", url)
});
