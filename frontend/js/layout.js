// Shared Sidebar + Topbar Layout (single source of truth for navigation)
window.ELMS_LAYOUT = (function () {
  function getMenuItems(role) {
    const home = window.ELMS_AUTH.dashboardForRole(role);
    const common = [
      { section: "Main" },
      { href: home, icon: "bi-speedometer2", label: "Dashboard" },
      { href: "apply-leave.html", icon: "bi-calendar-plus", label: "Apply Leave" },
      { href: "leave-balance.html", icon: "bi-pie-chart", label: "Leave Balance" },
      { href: "leave-list.html", icon: "bi-journal-check", label: role === "EMPLOYEE" ? "My Requests" : "Leave Requests" },
      { href: "calendar.html", icon: "bi-calendar3", label: "Leave Calendar" },
    ];

    if (role === "MANAGER") {
      common.push(
        { section: "Management" },
        { href: "reports.html", icon: "bi-bar-chart-line", label: "Team Reports" }
      );
    }

    if (role === "ADMIN") {
      common.push(
        { section: "Administration" },
        { href: "employees.html", icon: "bi-people", label: "Employees" },
        { href: "departments.html", icon: "bi-building", label: "Departments" },
        { href: "leave-types.html", icon: "bi-sliders", label: "Leave Types" },
        { href: "reports.html", icon: "bi-bar-chart-line", label: "Reports & Export" }
      );
    }

    common.push(
      { section: "Account" },
      { href: "settings.html", icon: "bi-gear", label: "Settings & Holidays" }
    );
    return common;
  }

  function render(pageTitle, activeHref, allowedRoles) {
    const user = window.ELMS_AUTH.requireAuth(allowedRoles);
    if (!user) return null;

    const currentPage = activeHref || window.location.pathname.split("/").pop();
    const items = getMenuItems(user.role);
    const esc = window.ELMS_API.escapeHtml;

    const navHtml = items
      .map((item) => {
        if (item.section) {
          return `<div class="sidebar-section-label">${esc(item.section)}</div>`;
        }
        const activeClass = currentPage === item.href ? "active" : "";
        return `
          <a class="sidebar-link ${activeClass}" href="${item.href}">
            <i class="bi ${item.icon}"></i>
            <span>${esc(item.label)}</span>
          </a>`;
      })
      .join("");

    const roleBadgeColor =
      user.role === "ADMIN"
        ? "bg-danger-subtle text-danger"
        : user.role === "MANAGER"
        ? "bg-warning-subtle text-warning-emphasis"
        : "bg-info-subtle text-info-emphasis";

    const sidebarEl = document.getElementById("sidebarMount");
    if (sidebarEl) {
      sidebarEl.innerHTML = `
        <div class="sidebar-overlay" id="sidebarOverlay"></div>
        <aside class="sidebar" id="appSidebar">
          <div class="sidebar-brand">
            <span class="brand-icon" style="width:36px;height:36px;font-size:1.1rem;">
              <i class="bi bi-calendar2-check-fill"></i>
            </span>
            <span>ELMS Portal</span>
          </div>
          <nav class="sidebar-nav">${navHtml}</nav>
          <div class="sidebar-footer">
            <button class="btn btn-outline-light btn-sm w-100 d-flex align-items-center justify-content-center gap-2" id="logoutBtn">
              <i class="bi bi-box-arrow-left"></i> Sign Out
            </button>
          </div>
        </aside>`;
    }

    const topbarEl = document.getElementById("topbarMount");
    if (topbarEl) {
      topbarEl.innerHTML = `
        <header class="topbar">
          <div class="d-flex align-items-center gap-3">
            <button class="btn btn-light btn-sm d-lg-none" id="sidebarToggle" aria-label="Toggle Menu">
              <i class="bi bi-list fs-5"></i>
            </button>
            <h1 class="h5 mb-0 fw-bold">${esc(pageTitle)}</h1>
          </div>
          <div class="d-flex align-items-center gap-3">
            <div class="text-end d-none d-sm-block">
              <div class="fw-semibold small">${esc(user.fullName)}</div>
              <div class="text-muted" style="font-size:0.75rem;">${esc(user.departmentName || user.employeeCode || "")}</div>
            </div>
            <span class="role-pill ${roleBadgeColor}">${esc(user.role)}</span>
          </div>
        </header>`;
    }

    const toggleBtn = document.getElementById("sidebarToggle");
    const sidebar = document.getElementById("appSidebar");
    const overlay = document.getElementById("sidebarOverlay");
    if (toggleBtn && sidebar && overlay) {
      toggleBtn.addEventListener("click", () => {
        sidebar.classList.toggle("open");
        overlay.classList.toggle("show");
      });
      overlay.addEventListener("click", () => {
        sidebar.classList.remove("open");
        overlay.classList.remove("show");
      });
    }

    const logoutBtn = document.getElementById("logoutBtn");
    if (logoutBtn) {
      logoutBtn.addEventListener("click", window.ELMS_AUTH.logout);
    }

    return user;
  }

  return { render };
})();
