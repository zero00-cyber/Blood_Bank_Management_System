(() => {
  const localHosts = ["localhost", "127.0.0.1"];
  const apiBase = window.SAKSHAM_API_BASE ||
    (localHosts.includes(window.location.hostname) && window.location.port === "5500"
      ? "http://localhost:8080"
      : "");
  const tokenKey = "saksham.accessToken";
  const roleKey = "saksham.accountType";
  const emailKey = "saksham.email";
  const managerKey = "saksham.adminManager";
  const bloodGroups = [
    "A_POSITIVE",
    "A_NEGATIVE",
    "B_POSITIVE",
    "B_NEGATIVE",
    "AB_POSITIVE",
    "AB_NEGATIVE",
    "O_POSITIVE",
    "O_NEGATIVE",
  ];
  const bloodComponents = ["WHOLE_BLOOD", "RED_CELLS", "PLASMA", "PLATELETS", "CRYOPRECIPITATE"];

  function getToken() {
    return sessionStorage.getItem(tokenKey) || "";
  }

  function getRole() {
    return sessionStorage.getItem(roleKey) || "";
  }

  function saveSession(data, fallbackRole = "USER") {
    sessionStorage.setItem(tokenKey, data.accessToken);
    sessionStorage.setItem(roleKey, data.accountType || fallbackRole);
    sessionStorage.setItem(emailKey, data.email || "");
    sessionStorage.setItem(managerKey, String(Boolean(data.adminManager)));
  }

  function isAdminManager() {
    return sessionStorage.getItem(managerKey) === "true";
  }

  function clearSession() {
    sessionStorage.removeItem(tokenKey);
    sessionStorage.removeItem(roleKey);
    sessionStorage.removeItem(emailKey);
    sessionStorage.removeItem(managerKey);
    window.location.href = pageUrl("index.html");
  }

  async function request(path, options = {}) {
    const headers = new Headers(options.headers || {});
    const publicAuthRequest = path === "/api/auth/login" || path === "/api/auth/user/register";
    const token = publicAuthRequest ? "" : getToken();
    if (token) headers.set("Authorization", `Bearer ${token}`);
    if (options.body && !(options.body instanceof FormData) && !headers.has("Content-Type")) {
      headers.set("Content-Type", "application/json");
    }

    const response = await fetch(`${apiBase}${path}`, { ...options, headers });
    const raw = await response.text();
    let data = null;
    if (raw) {
      try {
        data = JSON.parse(raw);
      } catch {
        data = raw;
      }
    }

    if (!response.ok) {
      if (response.status === 401 && token) {
        clearSession();
      }
      const message = typeof data === "string"
        ? data
        : data?.detail || data?.message || data?.error || `Request failed (${response.status})`;
      throw new Error(message);
    }
    return data;
  }

  async function download(path) {
    const headers = new Headers();
    const token = getToken();
    if (token) headers.set("Authorization", `Bearer ${token}`);
    const response = await fetch(`${apiBase}${path}`, { headers });
    if (!response.ok) {
      const raw = await response.text();
      let data = raw;
      try { data = JSON.parse(raw); } catch { /* Keep the server response text. */ }
      const message = typeof data === "string"
        ? data
        : data?.detail || data?.message || data?.error || `Download failed (${response.status})`;
      throw new Error(message);
    }

    const filename = response.headers.get("Content-Disposition")?.match(/filename="?([^";]+)"?/i)?.[1] || "request-document";
    const url = URL.createObjectURL(await response.blob());
    const link = document.createElement("a");
    link.href = url;
    link.download = filename;
    document.body.append(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  function fillBloodGroups() {
    document.querySelectorAll('select[name="bloodGroup"]').forEach((select) => {
      select.innerHTML = bloodGroups
        .map((group) => `<option value="${group}">${pretty(group)}</option>`)
        .join("");
    });
    fillBloodComponents();
  }

  function fillBloodComponents() {
    document.querySelectorAll('select[name="component"]').forEach((select) => {
      select.innerHTML = bloodComponents.map((component) => `<option value="${component}">${pretty(component)}</option>`).join("");
    });
  }

  function pretty(value) {
    return String(value || "")
      .replaceAll("_", " ")
      .replace(/\b\w/g, (character) => character.toUpperCase());
  }

  function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (character) => ({
      "&": "&amp;",
      "<": "&lt;",
      ">": "&gt;",
      '"': "&quot;",
      "'": "&#39;",
    })[character]);
  }

  function formObject(form) {
    return Object.fromEntries(new FormData(form).entries());
  }

  function showNotice(message, kind = "success") {
    const notice = document.querySelector("#notice");
    if (!notice) return;
    notice.textContent = message;
    notice.className = `notice ${kind === "error" ? "error" : kind === "info" ? "info" : ""}`;
    notice.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }

  function renderRows(target, rows, renderRow, emptyMessage) {
    if (!rows?.length) {
      target.className = "list-empty";
      target.textContent = emptyMessage;
      return;
    }
    target.className = "data-list";
    target.innerHTML = rows.map(renderRow).join("");
  }

  function pageUrl(filename) {
    const base = window.location.pathname.startsWith("/frontend/") ? "/frontend/" : "/";
    return `${base}${filename}`;
  }

  function requireRole(expectedRole) {
    if (!getToken() || getRole() !== expectedRole) {
      window.location.replace(pageUrl("index.html"));
      return false;
    }
    const label = document.querySelector("#session-label");
    if (label) label.textContent = `${pretty(getRole())} · ${sessionStorage.getItem(emailKey) || ""}`;
    document.querySelectorAll("[data-manager-only]").forEach((element) => element.classList.toggle("hidden", !isAdminManager()));
    document.querySelector("#logout-button")?.addEventListener("click", clearSession);
    fillBloodGroups();
    return true;
  }

  window.SakshamApi = {
    clearSession,
    download,
    escapeHtml,
    fillBloodGroups,
    fillBloodComponents,
    formObject,
    getRole,
    isAdminManager,
    getToken,
    pretty,
    pageUrl,
    renderRows,
    request,
    requireRole,
    saveSession,
    showNotice,
  };

  if ("serviceWorker" in navigator && window.location.protocol !== "file:") {
    window.addEventListener("load", () => navigator.serviceWorker.register(pageUrl("sw.js")).catch((error) => {
      console.info("Offline app shell is unavailable in this browser session.", error);
    }));
  }
})();
