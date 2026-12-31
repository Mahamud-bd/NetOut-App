(() => {
  const STORAGE_KEY = "netout_hub_state_v2";
  const LEGACY_STORAGE_KEY = "netout_hub_state_v1";

  const DEFAULT_MIRRORS = [
    { id: "primary", name: "NetOut Primary", url: "https://netout-app.pages.dev", builtin: true },
    { id: "mirror-pages", name: "NetOut Pages Mirror", url: "https://netout.pages.dev", builtin: true },
    { id: "mirror-vercel", name: "NetOut Vercel Mirror", url: "https://netout.vercel.app", builtin: true }
  ];

  const I18N = {
    bn: {
      installBtn: "ইনস্টল",
      settingsBtn: "সেটিংস",
      activeHostLabel: "সক্রিয় সাইট:",
      heroTitle: "আপনার পছন্দের মুভি, সিরিজ ও অ্যানিমে — এক জায়গায়",
      heroLead: "NetOut সাইটটির জন্য একটি দ্রুত, ডার্ক-সিনেমা লঞ্চার ও PWA অ্যাপ। মিরর পরিবর্তন, কাস্টম URL সংরক্ষণ, ফুলস্ক্রিন ভিউ এবং বাংলা ও ইংরেজি সাপোর্টসহ।",
      openInAppBtn: "অ্যাপে খুলুন",
      openBrowserBtn: "সরাসরি ব্রাউজারে",
      quickNavTitle: "দ্রুত নেভিগেশন",
      quickNavSub: "নির্বাচিত মিররের নির্দিষ্ট সেকশন সরাসরি খুলুন",
      navHome: "হোম",
      navMovies: "মুভিজ",
      navBrowse: "ব্রাউজ",
      navSearch: "খুঁজুন",
      navMyList: "মাই লিস্ট",
      mirrorsTitle: "মিরর ও কাস্টম URL",
      mirrorsSub: "একটি ডোমেইন ডাউন থাকলে সহজেই অন্য মিররে সুইচ করুন",
      addUrlBtn: "নতুন URL যোগ করুন",
      androidTitle: "Android APK সংস্করণ",
      androidDesc: "ব্রাউজারে অনেক সাইট iframe এমবেড ব্লক করে। সর্বোত্তম অভিজ্ঞতার জন্য প্রজেক্টের সাথে থাকা নেটিভ Android WebView APK ব্যবহার করুন:",
      featBack: "হার্ডওয়্যার ব্যাক বাটন ও রিফ্রেশ টুলবার",
      featFullscreen: "অটো ল্যান্ডস্কেপ ফুলস্ক্রিন ভিডিও সাপোর্ট",
      featGuard: "অবাঞ্ছিত পপআপ ও অ্যাড-রিডাইরেক্ট সুরক্ষা",
      featUrl: "ইন-অ্যাপ URL ও মিরর পরিবর্তন সুবিধা",
      downloadApkBtn: "APK ডাউনলোড (v1.2.0)",
      safetyTitle: "নিরাপত্তা ও ব্যবহার নোট",
      safetyBadge: "সতর্কতা",
      safetyDesc1: "NetOut একটি থার্ড-পার্টি ওয়েবসাইট। ব্রাউজার দিয়ে এমবেড মোডে ওপেন করলে কিছু সাইট নিরাপত্তার কারণে সরাসরি iframe লোড হতে দেয় না—তখন উপরের “সরাসরি ব্রাউজারে” বাটন ব্যবহার করুন।",
      safetyDesc2: "অপরিচিত পপআপ, ডাউনলোড বা লগইন প্রম্পটে ব্যক্তিগত তথ্য দেবেন না। অ্যাপটি শুধুমাত্র HTTPS লিংক অগ্রাধিকার দেয় এবং পপআপ গার্ড সক্রিয় রাখে।",
      popupGuardLabel: "ফ্রেম পপআপ গার্ড",
      popupGuardDesc: "এমবেড ভিউতে অবাঞ্ছিত পপআপ ও টপ-নেভিগেশন ব্লক রাখুন",
      footerNote: "NetOut Launcher — একটি কাস্টমাইজেবল মুভি অ্যাপ শেল (বাংলা ও English)।",
      openExternalShort: "নতুন ট্যাব",
      viewerHintText: "যদি পেজটি সাদা থাকে বা লোড না হয়, তবে সাইটটি iframe ব্লক করেছে — “নতুন ট্যাব” বা Android APK ব্যবহার করুন।",
      loadingText: "লোড হচ্ছে...",
      settingsModalTitle: "অ্যাপ সেটিংস ও URL",
      labelName: "নাম (ঐচ্ছিক)",
      labelUrl: "ওয়েবসাইট URL (https://)",
      saveUrlBtn: "সংরক্ষণ ও সক্রিয় করুন",
      directModeLabel: "ডিফল্টভাবে নতুন ট্যাবে খুলুন",
      directModeDesc: "iframe এড়িয়ে সবসময় ফুল ব্রাউজার ট্যাবে ওপেন হবে",
      resetBtn: "ডিফল্ট মিরর ফিরিয়ে আনুন",
      toastSwitched: "মিরর পরিবর্তন হয়েছে: ",
      toastSaved: "নতুন URL সংরক্ষিত হয়েছে",
      toastRemoved: "URL মুছে ফেলা হয়েছে",
      toastReset: "ডিফল্ট মিরর ফিরিয়ে আনা হয়েছে",
      toastInvalidUrl: "সঠিক https:// বা http:// URL দিন",
      toastCopied: "লিংক কপি হয়েছে",
      toastHttpWarn: "সতর্কতা: HTTP লিংক নিরাপদ নয়, HTTPS ব্যবহার করা উত্তম",
      activeTag: "সক্রিয়",
      removeAria: "URL মুছুন",
      copyAria: "URL কপি করুন"
    },
    en: {
      installBtn: "Install",
      settingsBtn: "Settings",
      activeHostLabel: "Active site:",
      heroTitle: "Your favorite movies, shows & anime — in one launcher",
      heroLead: "A fast, dark-cinema launcher and installable PWA built around NetOut. Switch mirrors, save custom URLs, use fullscreen mode, and toggle between Bangla and English.",
      openInAppBtn: "Open in App",
      openBrowserBtn: "Open Directly",
      quickNavTitle: "Quick Navigation",
      quickNavSub: "Jump directly to a section on your active mirror",
      navHome: "Home",
      navMovies: "Movies",
      navBrowse: "Browse",
      navSearch: "Search",
      navMyList: "My List",
      mirrorsTitle: "Mirrors & Custom URLs",
      mirrorsSub: "Easily switch domains if a mirror is unavailable or slow",
      addUrlBtn: "Add Custom URL",
      androidTitle: "Android APK Edition",
      androidDesc: "Many websites block browser iframe embeds. For the smoothest experience, use the companion native Android WebView APK:",
      featBack: "Hardware back navigation & refresh toolbar",
      featFullscreen: "Auto-landscape fullscreen video support",
      featGuard: "Popup & unwanted redirect guard",
      featUrl: "In-app URL & mirror manager",
      downloadApkBtn: "Download APK (v1.2.0)",
      safetyTitle: "Safety & Usage Note",
      safetyBadge: "Notice",
      safetyDesc1: "NetOut is a third-party website. Some browsers or sites restrict iframe embedding—if the viewer stays blank, tap “Open Directly” to launch it in a normal tab.",
      safetyDesc2: "Avoid entering personal data on unexpected popups, downloads, or login prompts. This launcher prefers HTTPS URLs and keeps frame popup protection enabled.",
      popupGuardLabel: "Frame Popup Guard",
      popupGuardDesc: "Block unwanted popups and top-level redirects inside the frame",
      footerNote: "NetOut Launcher — A customizable movie app shell (বাংলা & English).",
      openExternalShort: "New Tab",
      viewerHintText: "If the screen stays blank, the site restricts iframe embeds — use “New Tab” or the Android APK.",
      loadingText: "Loading...",
      settingsModalTitle: "App Settings & URLs",
      labelName: "Label (optional)",
      labelUrl: "Website URL (https://)",
      saveUrlBtn: "Save & Set Active",
      directModeLabel: "Open in new tab by default",
      directModeDesc: "Skip the embedded frame and launch directly in the browser",
      resetBtn: "Restore Default Mirrors",
      toastSwitched: "Switched to: ",
      toastSaved: "Custom URL saved",
      toastRemoved: "URL removed",
      toastReset: "Default mirrors restored",
      toastInvalidUrl: "Please enter a valid https:// or http:// URL",
      toastCopied: "Link copied",
      toastHttpWarn: "Warning: HTTP is insecure; HTTPS is recommended",
      activeTag: "Active",
      removeAria: "Remove URL",
      copyAria: "Copy URL"
    }
  };

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed.mirrors) && parsed.mirrors.length > 0) {
          return {
            lang: parsed.lang === "en" ? "en" : "bn",
            activeId: parsed.activeId || parsed.mirrors[0].id,
            mirrors: parsed.mirrors,
            popupGuard: parsed.popupGuard !== false,
            openDirect: parsed.openDirect === true
          };
        }
      }
      const legacyRaw = localStorage.getItem(LEGACY_STORAGE_KEY);
      if (legacyRaw) {
        const legacy = JSON.parse(legacyRaw);
        const customMirrors = Array.isArray(legacy.mirrors)
          ? legacy.mirrors.filter((m) => m && !m.builtin)
          : [];
        const migrated = {
          lang: legacy.lang === "en" ? "en" : "bn",
          activeId: DEFAULT_MIRRORS[0].id,
          mirrors: [...customMirrors, ...DEFAULT_MIRRORS.map((m) => ({ ...m }))],
          popupGuard: legacy.popupGuard !== false,
          openDirect: legacy.openDirect === true
        };
        localStorage.setItem(STORAGE_KEY, JSON.stringify(migrated));
        return migrated;
      }
    } catch (_) {
      // Ignore storage errors
    }
    return {
      lang: "bn",
      activeId: DEFAULT_MIRRORS[0].id,
      mirrors: DEFAULT_MIRRORS.map((m) => ({ ...m })),
      popupGuard: true,
      openDirect: false
    };
  }

  let state = loadState();
  let deferredInstallPrompt = null;
  let toastTimer = null;
  let currentViewerPath = "/";

  const el = {
    topbar: document.getElementById("topbar"),
    launcherShell: document.getElementById("launcher-shell"),
    viewerShell: document.getElementById("viewer-shell"),
    activeHostText: document.getElementById("active-host-text"),
    btnLaunchViewer: document.getElementById("btn-launch-viewer"),
    btnLaunchExternal: document.getElementById("btn-launch-external"),
    btnInstall: document.getElementById("btn-install"),
    btnOpenSettings: document.getElementById("btn-open-settings"),
    btnAddMirrorOpen: document.getElementById("btn-add-mirror-open"),
    btnLangToggle: document.getElementById("btn-lang-toggle"),
    destGrid: document.getElementById("dest-grid"),
    mirrorList: document.getElementById("mirror-list"),
    togglePopupGuard: document.getElementById("toggle-popup-guard"),
    toggleOpenDirect: document.getElementById("toggle-open-direct"),
    settingsModal: document.getElementById("settings-modal"),
    btnCloseSettings: document.getElementById("btn-close-settings"),
    addUrlForm: document.getElementById("add-url-form"),
    inputUrlLabel: document.getElementById("input-url-label"),
    inputUrlValue: document.getElementById("input-url-value"),
    urlError: document.getElementById("url-error"),
    btnResetDefaults: document.getElementById("btn-reset-defaults"),
    viewerIframe: document.getElementById("viewer-iframe"),
    viewerCurrentUrl: document.getElementById("viewer-current-url"),
    viewerLoader: document.getElementById("viewer-loader"),
    viewerHint: document.getElementById("viewer-hint"),
    btnDismissHint: document.getElementById("btn-dismiss-hint"),
    btnViewerBack: document.getElementById("btn-viewer-back"),
    btnViewerRefresh: document.getElementById("btn-viewer-refresh"),
    btnViewerMirror: document.getElementById("btn-viewer-mirror"),
    btnViewerFullscreen: document.getElementById("btn-viewer-fullscreen"),
    btnViewerExternal: document.getElementById("btn-viewer-external"),
    toast: document.getElementById("toast")
  };

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (_) {
      // Ignore storage errors
    }
  }

  function t(key) {
    return (I18N[state.lang] && I18N[state.lang][key]) || I18N.en[key] || key;
  }

  function showToast(msg) {
    el.toast.textContent = msg;
    el.toast.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      el.toast.hidden = true;
    }, 2800);
  }

  function normalizeUrl(raw) {
    const trimmed = (raw || "").trim();
    if (!trimmed) return null;
    try {
      const parsed = new URL(trimmed);
      if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return null;
      return parsed.origin + parsed.pathname.replace(/\/+$/, "");
    } catch (_) {
      return null;
    }
  }

  function getActiveMirror() {
    return state.mirrors.find((m) => m.id === state.activeId) || state.mirrors[0];
  }

  function getHostLabel(url) {
    try {
      return new URL(url).host;
    } catch (_) {
      return url;
    }
  }

  function buildTargetUrl(baseUrl, path) {
    const cleanBase = baseUrl.replace(/\/+$/, "");
    const cleanPath = !path || path === "/" ? "" : path.startsWith("/") ? path : `/${path}`;
    return cleanBase + cleanPath;
  }

  function applyTranslations() {
    document.documentElement.lang = state.lang;
    document.documentElement.dataset.lang = state.lang;
    document.querySelectorAll("[data-i18n]").forEach((node) => {
      const key = node.getAttribute("data-i18n");
      node.textContent = t(key);
    });
    document.querySelectorAll("[data-lang-choice]").forEach((chip) => {
      chip.classList.toggle("active", chip.getAttribute("data-lang-choice") === state.lang);
    });
  }

  function renderActiveHost() {
    const active = getActiveMirror();
    el.activeHostText.textContent = getHostLabel(active.url);
    el.btnLaunchExternal.href = active.url;
    el.togglePopupGuard.checked = state.popupGuard;
    el.toggleOpenDirect.checked = state.openDirect;
  }

  function renderMirrors() {
    const active = getActiveMirror();
    el.mirrorList.innerHTML = "";

    state.mirrors.forEach((mirror) => {
      const isActive = mirror.id === active.id;
      const item = document.createElement("div");
      item.className = "mirror-item" + (isActive ? " active" : "");

      const selectBtn = document.createElement("button");
      selectBtn.type = "button";
      selectBtn.className = "mirror-select-btn";
      selectBtn.setAttribute("role", "radio");
      selectBtn.setAttribute("aria-checked", String(isActive));

      const radio = document.createElement("span");
      radio.className = "mirror-radio";
      radio.setAttribute("aria-hidden", "true");

      const info = document.createElement("span");
      info.className = "mirror-info";

      const nameEl = document.createElement("span");
      nameEl.className = "mirror-name";
      nameEl.textContent = mirror.name;

      const urlEl = document.createElement("span");
      urlEl.className = "mirror-url";
      urlEl.textContent = mirror.url;

      info.append(nameEl, urlEl);
      selectBtn.append(radio, info);
      selectBtn.addEventListener("click", () => {
        state.activeId = mirror.id;
        saveState();
        renderActiveHost();
        renderMirrors();
        showToast(t("toastSwitched") + mirror.name);
      });

      const actions = document.createElement("div");
      actions.className = "mirror-actions";

      const copyBtn = document.createElement("button");
      copyBtn.type = "button";
      copyBtn.className = "icon-btn-sm";
      copyBtn.title = t("copyAria");
      copyBtn.setAttribute("aria-label", t("copyAria"));
      copyBtn.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg>';
      copyBtn.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText(mirror.url);
          showToast(t("toastCopied"));
        } catch (_) {
          showToast(mirror.url);
        }
      });
      actions.appendChild(copyBtn);

      if (!mirror.builtin || state.mirrors.length > 1) {
        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "icon-btn-sm danger";
        delBtn.title = t("removeAria");
        delBtn.setAttribute("aria-label", t("removeAria"));
        delBtn.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/></svg>';
        delBtn.addEventListener("click", () => {
          state.mirrors = state.mirrors.filter((m) => m.id !== mirror.id);
          if (state.activeId === mirror.id) {
            state.activeId = state.mirrors[0].id;
          }
          saveState();
          renderActiveHost();
          renderMirrors();
          showToast(t("toastRemoved"));
        });
        actions.appendChild(delBtn);
      }

      item.append(selectBtn, actions);
      el.mirrorList.appendChild(item);
    });
  }

  function applyIframeSandbox() {
    if (state.popupGuard) {
      el.viewerIframe.setAttribute(
        "sandbox",
        "allow-scripts allow-same-origin allow-forms allow-presentation"
      );
    } else {
      el.viewerIframe.removeAttribute("sandbox");
    }
  }

  function openUrl(path = "/") {
    const active = getActiveMirror();
    const targetUrl = buildTargetUrl(active.url, path);

    if (state.openDirect) {
      window.open(targetUrl, "_blank", "noopener,noreferrer");
      return;
    }

    currentViewerPath = path;
    el.viewerCurrentUrl.textContent = targetUrl;
    el.btnViewerExternal.href = targetUrl;
    el.viewerLoader.classList.remove("hidden");
    el.launcherShell.hidden = true;
    el.viewerShell.hidden = false;

    applyIframeSandbox();
    el.viewerIframe.src = targetUrl;

    // Fallback fade out in case cross-origin load event behaves silently
    setTimeout(() => {
      el.viewerLoader.classList.add("hidden");
    }, 3500);
  }

  function closeViewer() {
    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {});
    }
    el.viewerIframe.src = "about:blank";
    el.viewerShell.hidden = true;
    el.launcherShell.hidden = false;
  }

  function openModal() {
    el.urlError.hidden = true;
    el.settingsModal.hidden = false;
    el.inputUrlValue.focus();
  }

  function closeModal() {
    el.settingsModal.hidden = true;
  }

  // Event listeners
  window.addEventListener("scroll", () => {
    el.topbar.classList.toggle("scrolled", window.scrollY > 18);
  }, { passive: true });

  el.btnLangToggle.addEventListener("click", () => {
    state.lang = state.lang === "bn" ? "en" : "bn";
    saveState();
    applyTranslations();
    renderMirrors();
  });

  el.btnLaunchViewer.addEventListener("click", () => openUrl("/"));

  el.destGrid.addEventListener("click", (e) => {
    const card = e.target.closest(".dest-card");
    if (!card) return;
    openUrl(card.getAttribute("data-path") || "/");
  });

  el.btnOpenSettings.addEventListener("click", openModal);
  el.btnAddMirrorOpen.addEventListener("click", openModal);
  el.btnCloseSettings.addEventListener("click", closeModal);
  el.settingsModal.addEventListener("click", (e) => {
    if (e.target === el.settingsModal) closeModal();
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      if (!el.settingsModal.hidden) closeModal();
      else if (!el.viewerShell.hidden && !document.fullscreenElement) closeViewer();
    }
  });

  el.addUrlForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const normalized = normalizeUrl(el.inputUrlValue.value);
    if (!normalized) {
      el.urlError.textContent = t("toastInvalidUrl");
      el.urlError.hidden = false;
      return;
    }
    if (normalized.startsWith("http://")) {
      showToast(t("toastHttpWarn"));
    } else {
      showToast(t("toastSaved"));
    }

    const label = el.inputUrlLabel.value.trim() || getHostLabel(normalized);
    const id = "custom-" + Date.now();
    state.mirrors.unshift({ id, name: label, url: normalized, builtin: false });
    state.activeId = id;
    saveState();
    el.addUrlForm.reset();
    el.urlError.hidden = true;
    renderActiveHost();
    renderMirrors();
    closeModal();
  });

  el.togglePopupGuard.addEventListener("change", () => {
    state.popupGuard = el.togglePopupGuard.checked;
    saveState();
  });

  el.toggleOpenDirect.addEventListener("change", () => {
    state.openDirect = el.toggleOpenDirect.checked;
    saveState();
  });

  el.btnResetDefaults.addEventListener("click", () => {
    state.mirrors = DEFAULT_MIRRORS.map((m) => ({ ...m }));
    state.activeId = DEFAULT_MIRRORS[0].id;
    state.popupGuard = true;
    state.openDirect = false;
    saveState();
    renderActiveHost();
    renderMirrors();
    closeModal();
    showToast(t("toastReset"));
  });

  // Viewer controls
  el.viewerIframe.addEventListener("load", () => {
    el.viewerLoader.classList.add("hidden");
  });

  el.btnViewerBack.addEventListener("click", closeViewer);
  el.btnViewerRefresh.addEventListener("click", () => {
    el.viewerLoader.classList.remove("hidden");
    const active = getActiveMirror();
    el.viewerIframe.src = buildTargetUrl(active.url, currentViewerPath);
  });

  el.btnViewerMirror.addEventListener("click", () => {
    if (state.mirrors.length < 2) return;
    const idx = state.mirrors.findIndex((m) => m.id === state.activeId);
    const next = state.mirrors[(idx + 1) % state.mirrors.length];
    state.activeId = next.id;
    saveState();
    renderActiveHost();
    renderMirrors();
    showToast(t("toastSwitched") + next.name);
    openUrl(currentViewerPath);
  });

  el.btnViewerFullscreen.addEventListener("click", () => {
    if (!document.fullscreenElement) {
      el.viewerShell.requestFullscreen?.().catch(() => {});
    } else {
      document.exitFullscreen?.().catch(() => {});
    }
  });

  el.btnDismissHint.addEventListener("click", () => {
    el.viewerHint.hidden = true;
  });

  // PWA Install Prompt
  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    el.btnInstall.hidden = false;
  });

  el.btnInstall.addEventListener("click", async () => {
    if (!deferredInstallPrompt) return;
    deferredInstallPrompt.prompt();
    await deferredInstallPrompt.userChoice;
    deferredInstallPrompt = null;
    el.btnInstall.hidden = true;
  });

  // Register Service Worker
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    });
  }

  async function syncRemoteMirrors() {
    try {
      const res = await fetch("./config.json", { cache: "no-store" });
      if (!res.ok) return;
      const cfg = await res.json();
      if (!Array.isArray(cfg.mirrors) || cfg.mirrors.length === 0) return;

      const customMirrors = state.mirrors.filter((m) => !m.builtin);
      const nextBuiltins = [];
      for (let i = 0; i < cfg.mirrors.length; i++) {
        const norm = normalizeUrl(cfg.mirrors[i].url);
        if (!norm || !norm.startsWith("https://")) continue;
        const id = i === 0 ? "primary" : "mirror-" + i;
        nextBuiltins.push({
          id,
          name: cfg.mirrors[i].name || getHostLabel(norm),
          url: norm,
          builtin: true
        });
      }
      if (nextBuiltins.length === 0) return;
      const merged = [...customMirrors];
      for (const bm of nextBuiltins) {
        if (!merged.some((m) => m.url.toLowerCase() === bm.url.toLowerCase())) {
          merged.push(bm);
        }
      }
      const prevUrls = state.mirrors.map((m) => m.url).join("|");
      const nextUrls = merged.map((m) => m.url).join("|");
      if (prevUrls !== nextUrls) {
        state.mirrors = merged;
        if (!state.mirrors.some((m) => m.id === state.activeId)) {
          state.activeId = state.mirrors[0].id;
        }
        saveState();
        renderActiveHost();
        renderMirrors();
      }
    } catch (_) {
      // Offline — keep saved mirrors
    }
  }

  // Init
  applyTranslations();
  renderActiveHost();
  renderMirrors();
  syncRemoteMirrors();
})();
