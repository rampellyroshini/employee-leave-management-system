// Shared Fetch API helper + UI utilities
window.ELMS_API = (function () {
  const TOKEN_KEY = "elms_token";

  async function request(path, options = {}) {
    const token = localStorage.getItem(TOKEN_KEY);
    const headers = Object.assign(
      { "Content-Type": "application/json", Accept: "application/json" },
      options.headers || {}
    );
    if (token) {
      headers["Authorization"] = `Bearer ${token}`;
    }

    let response;
    try {
      response = await fetch(`${window.ELMS_CONFIG.API_BASE_URL}${path}`, {
        ...options,
        headers,
      });
    } catch (networkErr) {
      throw new Error(
        "Unable to reach the backend API. Make sure the Spring Boot server is running."
      );
    }

    const contentType = response.headers.get("content-type") || "";
    const data = contentType.includes("application/json")
      ? await response.json().catch(() => null)
      : null;

    if (response.status === 401 && !path.startsWith("/auth/login")) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem("elms_user");
      if (!window.location.pathname.endsWith("login.html")) {
        window.location.href = "login.html";
      }
      throw new Error((data && data.message) || "Session expired. Please sign in again.");
    }

    if (!response.ok) {
      let msg = (data && data.message) || `Request failed (${response.status})`;
      if (data && data.errors) {
        const firstErr = Object.values(data.errors)[0];
        if (firstErr) msg = firstErr;
      }
      throw new Error(msg);
    }

    return data;
  }

  function escapeHtml(str) {
    if (str === null || str === undefined) return "";
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function showToast(message, type = "success") {
    let container = document.getElementById("elmsToastContainer");
    if (!container) {
      container = document.createElement("div");
      container.id = "elmsToastContainer";
      container.className = "toast-container-custom";
      document.body.appendChild(container);
    }
    const bgClass =
      type === "danger"
        ? "text-bg-danger"
        : type === "warning"
        ? "text-bg-warning"
        : type === "info"
        ? "text-bg-info"
        : "text-bg-success";

    const toastEl = document.createElement("div");
    toastEl.className = `toast align-items-center ${bgClass} border-0 show mb-2 shadow`;
    toastEl.setAttribute("role", "alert");
    toastEl.innerHTML = `
      <div class="d-flex">
        <div class="toast-body">${escapeHtml(message)}</div>
        <button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Close"></button>
      </div>`;
    toastEl.querySelector("button").addEventListener("click", () => toastEl.remove());
    container.appendChild(toastEl);
    setTimeout(() => toastEl.remove(), 4200);
  }

  function formatDate(isoDate) {
    if (!isoDate) return "—";
    const d = new Date(isoDate + "T00:00:00");
    if (isNaN(d.getTime())) return isoDate;
    return d.toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" });
  }

  function formatDateTime(iso) {
    if (!iso) return "—";
    const d = new Date(iso);
    if (isNaN(d.getTime())) return iso;
    return d.toLocaleString("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    });
  }

  function statusBadge(status) {
    const s = (status || "").toUpperCase();
    const cls =
      s === "APPROVED"
        ? "badge-approved"
        : s === "REJECTED"
        ? "badge-rejected"
        : s === "CANCELLED"
        ? "badge-cancelled"
        : "badge-pending";
    return `<span class="badge ${cls} px-2 py-1 fw-semibold">${escapeHtml(s)}</span>`;
  }

  return {
    get: (path) => request(path, { method: "GET" }),
    post: (path, body) => request(path, { method: "POST", body: JSON.stringify(body) }),
    put: (path, body) => request(path, { method: "PUT", body: body ? JSON.stringify(body) : undefined }),
    del: (path) => request(path, { method: "DELETE" }),
    escapeHtml,
    showToast,
    formatDate,
    formatDateTime,
    statusBadge,
  };
})();
