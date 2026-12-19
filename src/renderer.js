const $ = (id) => document.getElementById(id);
const startMenu = $("start-menu");
const quickPanel = $("quick-panel");
const toast = $("toast");
const modal = $("app-modal");
let toastTimer;
let currentTheme = localStorage.getItem("onyx-theme") || "blood";

function updateClock() {
  const now = new Date();
  $("clock").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
  $("tray-time").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
  $("date").textContent = now.toLocaleDateString([], { weekday: "short", month: "short", day: "numeric" });
  $("big-date").textContent = now.toLocaleDateString([], { day: "numeric", month: "long" });
  $("full-date").textContent = now.toLocaleDateString([], { weekday: "long", year: "numeric" });
}
updateClock();
setInterval(updateClock, 1000);

function showToast(message) {
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.add("hidden"), 3400);
}

function closePanels() {
  startMenu.classList.add("hidden");
  quickPanel.classList.add("hidden");
}

function showModal(title, html) {
  $("modal-title").textContent = title;
  $("modal-content").innerHTML = html;
  modal.classList.remove("hidden");
  closePanels();
}

async function launchDiscord() {
  const result = await window.onyx.openDiscord();
  showToast(result.ok ? "Launching Discord…" : result.message);
}

async function launchOpera() {
  const result = await window.onyx.openOperaGX();
  showToast(result.ok ? "Launching Opera GX…" : result.message);
}

async function launchGame(game) {
  const result = await window.onyx.launchGame(game);
  showToast(result.ok ? (game === "roblox" ? "Opening Roblox…" : "Opening Steam…") : result.message);
}

async function openFolder(folder) {
  const result = await window.onyx.openKnownFolder(folder);
  if (!result.ok) showToast(result.message);
}

function openApp(name) {
  if (name === "games") {
    showModal("Game Center", `
      <p class="modal-intro">Your games, ready when you are.</p>
      <div class="launch-grid">
        <button class="launch-card" data-game="roblox"><b class="launch-icon">R</b><strong>Roblox</strong><small>Open Roblox home</small></button>
        <button class="launch-card" data-game="steam"><b class="launch-icon">S</b><strong>Steam</strong><small>Open Steam client</small></button>
        <button class="launch-card" data-launch="discord"><b class="launch-icon">D</b><strong>Discord</strong><small>Chat & voice</small></button>
        <button class="launch-card" data-launch="opera"><b class="launch-icon">◉</b><strong>Opera GX</strong><small>Gaming browser</small></button>
      </div><p class="hint">These shortcuts open the apps or services installed on your PC. ONYX does not modify game clients.</p>`);
  } else if (name === "files") {
    const folders = [["home","Home"],["desktop","Desktop"],["documents","Documents"],["downloads","Downloads"],["pictures","Pictures"],["music","Music"],["videos","Videos"]];
    showModal("File Manager", `<p class="modal-intro">Open a Windows folder in File Explorer.</p><div class="folder-list">${folders.map(([key,label]) => `<button class="folder-row" data-folder="${key}"><span>▰</span><b>${label}</b><span class="row-arrow">↗</span></button>`).join("")}</div><p class="hint">Your files remain managed by Windows. ONYX opens the selected folder safely in File Explorer.</p>`);
  } else if (name === "settings") {
    showModal("Settings", `
      <p class="modal-intro">Make your ONYX desktop yours.</p>
      <label class="setting-label" for="theme-select">Accent theme</label>
      <select id="theme-select" class="theme-select"><option value="blood">Blood Red</option><option value="solar">Solar Sunset</option><option value="violet">Dark Violet</option></select>
      <div class="setting-row"><div><b>Remember theme</b><small>Saved on this PC in this app</small></div><span class="live-label"><i></i> ON</span></div>
      <p class="hint">More options like wallpaper, startup behaviour and pinned apps will be added later.</p>`);
    $("theme-select").value = currentTheme;
    $("theme-select").addEventListener("change", (event) => setTheme(event.target.value));
  } else if (name === "monitor") {
    showModal("System Monitor", `<p class="modal-intro">Live information from your Windows PC.</p><div class="monitor-grid"><div class="monitor-stat"><small>CPU USAGE</small><b id="modal-cpu">--%</b></div><div class="monitor-stat"><small>MEMORY USED</small><b id="modal-memory">--%</b></div></div><div class="system-details" id="system-details">Loading system details…</div><button class="primary-button" id="refresh-system">Refresh information</button>`);
    refreshSystem(true);
    $("refresh-system").addEventListener("click", () => refreshSystem(true));
  } else if (name === "ai") {
    showModal("ONYX AI", "<p class='modal-intro'>Your AI workspace is planned.</p><p>Future support can connect to Ollama running locally on your PC. API keys will be stored locally and never committed to GitHub.</p>");
  }
}

async function refreshSystem(updateModal) {
  try {
    const info = await window.onyx.getSystemInfo();
    $("cpu-value").textContent = info.cpuPercent + "%";
    $("cpu-meter").style.width = info.cpuPercent + "%";
    $("memory-value").textContent = info.memoryPercent + "%";
    $("memory-meter").style.width = info.memoryPercent + "%";
    $("system-caption").textContent = info.cpuCores + " logical CPU cores · " + formatBytes(info.memoryTotal) + " RAM";
    if (updateModal && $("modal-cpu")) {
      $("modal-cpu").textContent = info.cpuPercent + "%";
      $("modal-memory").textContent = info.memoryPercent + "%";
      $("system-details").textContent = info.cpuName + "\n" + info.architecture + " · Windows " + info.osRelease + "\n" + formatBytes(info.memoryUsed) + " used of " + formatBytes(info.memoryTotal);
    }
  } catch {
    $("system-caption").textContent = "System information unavailable.";
  }
}

function formatBytes(bytes) {
  return (bytes / 1024 / 1024 / 1024).toFixed(1) + " GB";
}

function setTheme(theme) {
  const allowed = ["blood", "solar", "violet"];
  if (!allowed.includes(theme)) return;
  currentTheme = theme;
  localStorage.setItem("onyx-theme", theme);
  document.documentElement.dataset.theme = theme;
  showToast("Theme updated.");
}

$("start-button").addEventListener("click", () => {
  quickPanel.classList.add("hidden");
  startMenu.classList.toggle("hidden");
  $("app-search").focus();
});
$("quick-button").addEventListener("click", () => {
  startMenu.classList.add("hidden");
  quickPanel.classList.toggle("hidden");
});
$("tray-button").addEventListener("click", () => $("quick-button").click());
$("quick-close").addEventListener("click", () => quickPanel.classList.add("hidden"));
$("quick-theme").addEventListener("click", () => {
  const next = currentTheme === "blood" ? "solar" : currentTheme === "solar" ? "violet" : "blood";
  setTheme(next);
});
$("quick-monitor").addEventListener("click", () => openApp("monitor"));
$("quick-files").addEventListener("click", () => openFolder("downloads"));
$("discord-button").addEventListener("click", launchDiscord);
$("dock-discord").addEventListener("click", launchDiscord);
$("dock-opera").addEventListener("click", launchOpera);
$("dock-opera").addEventListener("click", launchOpera);
$("dock-games").addEventListener("click", () => openApp("games"));
$("open-monitor").addEventListener("click", () => openApp("monitor"));
$("modal-close").addEventListener("click", () => modal.classList.add("hidden"));
modal.addEventListener("click", (event) => { if (event.target === modal) modal.classList.add("hidden"); });
document.addEventListener("click", (event) => {
  const appButton = event.target.closest("[data-app]");
  const gameButton = event.target.closest("[data-game]");
  const launchButton = event.target.closest("[data-launch]");
  const folderButton = event.target.closest("[data-folder]");
  if (appButton) openApp(appButton.dataset.app);
  if (gameButton) launchGame(gameButton.dataset.game);
  if (launchButton?.dataset.launch === "opera") launchOpera();
  if (launchButton?.dataset.launch === "discord") launchDiscord();
  if (folderButton) openFolder(folderButton.dataset.folder);
});
$("app-search").addEventListener("input", (event) => {
  const query = event.target.value.toLowerCase();
  document.querySelectorAll("#start-app-list .start-item").forEach((item) => {
    item.hidden = !item.textContent.toLowerCase().includes(query);
  });
});
document.addEventListener("keydown", (event) => {
  if (event.key === "Escape") {
    closePanels();
    modal.classList.add("hidden");
  }
});
document.documentElement.dataset.theme = currentTheme;
refreshSystem(false);
setInterval(() => refreshSystem(false), 2500);
