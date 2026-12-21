(function () {
  const clockEl = document.getElementById("nptClock");
  const yearEl = document.getElementById("yearNow");
  const toastEl = document.getElementById("toast");
  const downloadBtn = document.getElementById("downloadBtn");
  const apkStatus = document.getElementById("apkStatus");
  const copyPageBtn = document.getElementById("copyPageBtn");
  const mobileToggle = document.getElementById("mobileToggle");
  const navLinks = document.getElementById("navLinks");

  if (yearEl) {
    yearEl.textContent = String(new Date().getFullYear());
  }

  function showToast(msg) {
    if (!toastEl) return;
    toastEl.textContent = msg;
    toastEl.classList.add("show");
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => {
      toastEl.classList.remove("show");
    }, 3600);
  }

  // Live Nepal Time (Asia/Kathmandu, UTC+5:45)
  function updateNepalClock() {
    if (!clockEl) return;
    try {
      const formatter = new Intl.DateTimeFormat("en-US", {
        timeZone: "Asia/Kathmandu",
        hour: "2-digit",
        minute: "2-digit",
        second: "2-digit",
        hour12: true
      });
      clockEl.textContent = "NPT " + formatter.format(new Date());
    } catch {
      const now = new Date();
      const utcMs = now.getTime() + now.getTimezoneOffset() * 60000;
      const npt = new Date(utcMs + (5 * 60 + 45) * 60000);
      clockEl.textContent = "NPT " + npt.toTimeString().slice(0, 8);
    }
  }
  updateNepalClock();
  setInterval(updateNepalClock, 1000);

  // Mobile nav menu
  if (mobileToggle && navLinks) {
    mobileToggle.addEventListener("click", () => {
      navLinks.classList.toggle("open");
    });
    navLinks.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => navLinks.classList.remove("open"));
    });
  }

  // FAQ accordion
  document.querySelectorAll(".faq-item .faq-q").forEach((btn) => {
    btn.addEventListener("click", () => {
      const item = btn.closest(".faq-item");
      if (!item) return;
      const isOpen = item.classList.contains("open");
      document.querySelectorAll(".faq-item.open").forEach((el) => el.classList.remove("open"));
      if (!isOpen) item.classList.add("open");
    });
  });

  // Copy page URL
  if (copyPageBtn) {
    copyPageBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(window.location.href);
        showToast("Website link copied!");
      } catch {
        showToast("Copy failed — copy the address bar link manually.");
      }
    });
  }

  // Hydrate APK download info from docs/config.json
  fetch("config.json", { cache: "no-store" })
    .then((res) => (res.ok ? res.json() : null))
    .then((cfg) => {
      if (!cfg) return;

      const vText = "v" + (cfg.versionName || "1.0");
      const appVersion = document.getElementById("appVersion");
      const notesVersion = document.getElementById("notesVersion");
      const appBuild = document.getElementById("appBuild");
      const minAndroid = document.getElementById("minAndroid");
      const updatedAt = document.getElementById("updatedAt");
      const supportLink = document.getElementById("supportLink");
      const notesList = document.getElementById("releaseNotesList");

      if (appVersion) appVersion.textContent = vText;
      if (notesVersion) notesVersion.textContent = vText;
      if (appBuild) appBuild.textContent = "#" + (cfg.versionCode || 1);
      if (minAndroid && cfg.minAndroid) minAndroid.textContent = cfg.minAndroid;
      if (updatedAt && cfg.updatedAt) updatedAt.textContent = cfg.updatedAt;
      if (supportLink && cfg.supportEmail) {
        supportLink.href = "mailto:" + cfg.supportEmail;
      }

      if (notesList && Array.isArray(cfg.releaseNotes) && cfg.releaseNotes.length > 0) {
        notesList.innerHTML = "";
        cfg.releaseNotes.forEach((line) => {
          const li = document.createElement("li");
          li.textContent = line;
          notesList.appendChild(li);
        });
      }

      const cleanUrl = typeof cfg.apkUrl === "string" ? cfg.apkUrl.trim() : "";
      const isHttps = cleanUrl.startsWith("https://");

      if (downloadBtn) {
        if (isHttps) {
          downloadBtn.href = cleanUrl;
          downloadBtn.setAttribute("target", "_blank");
          downloadBtn.setAttribute("rel", "noopener noreferrer");
          if (apkStatus) {
            apkStatus.textContent = "Ready to download — verified HTTPS release link active.";
            apkStatus.classList.add("ready");
          }
        } else {
          downloadBtn.href = "#download";
          downloadBtn.addEventListener("click", (e) => {
            e.preventDefault();
            showToast("Admin: upload the APK to GitHub Releases and paste the link into docs/config.json.");
          });
          if (apkStatus) {
            apkStatus.textContent =
              "Setup step: upload your APK to GitHub Releases, then paste its https:// URL into docs/config.json.";
          }
        }
      }
    })
    .catch(() => {
      if (apkStatus) {
        apkStatus.textContent = "Upload your APK to GitHub Releases and update docs/config.json to enable direct download.";
      }
    });
})();
