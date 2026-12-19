const $ = (id) => document.getElementById(id);
const startMenu = $("start-menu");
const toast = $("toast");
const modal = $("app-modal");
let toastTimer;

function updateClock() {
  const now = new Date();
  $("clock").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
  $("tray-time").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
  $("date").textContent = now.toLocaleDateString([], { weekday: "short", month: "short", day: "numeric" });
}
updateClock();
setInterval(updateClock, 1000);

function showToast(message) {
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.add("hidden"), 3400);
}

function openApp(name) {
  const apps = {
    games: ["Game Center", "Your game library will live here. The first release will support adding installed games and launching them from ONYX."],
    files: ["File Manager", "The ONYX file manager is planned for a later build. Windows File Explorer remains available in the meantime."],
    settings: ["Settings", "Theme controls, wallpaper selection, startup preferences and desktop customisation are planned here."],
    monitor: ["System Monitor", "Live CPU, memory, GPU and process monitoring will be added in a future milestone."],
    ai: ["ONYX AI", "Connect a local Ollama model or an AI API in a future release. Keep API keys private and never commit them to GitHub."]
  };
  const entry = apps[name];
  if (!entry) return;
  $("modal-title").textContent = entry[0];
  $("modal-content").textContent = entry[1];
  modal.classList.remove("hidden");
  startMenu.classList.add("hidden");
}

async function launchOpera() {
  const result = await window.onyx.openOperaGX();
  if (result.ok) showToast("Launching Opera GX…");
  else showToast(result.message || "Opera GX could not be opened.");
}

$("start-button").addEventListener("click", () => startMenu.classList.toggle("hidden"));
$("opera-button").addEventListener("click", launchOpera);
$("dock-opera").addEventListener("click", launchOpera);
$("start-opera").addEventListener("click", launchOpera);
$("modal-close").addEventListener("click", () => modal.classList.add("hidden"));
$("app-modal").addEventListener("click", (event) => {
  if (event.target === modal) modal.classList.add("hidden");
});
document.querySelectorAll("[data-app]").forEach((button) => {
  button.addEventListener("click", () => openApp(button.dataset.app));
});
document.addEventListener("keydown", (event) => {
  if (event.key === "Escape") {
    startMenu.classList.add("hidden");
    modal.classList.add("hidden");
  }
});
