// Shared Dashboard rendering helper
window.ELMS_DASHBOARD = (function () {
  function statCard(label, value, icon, bg, color) {
    return `
      <div class="col-sm-6 col-xl-3">
        <div class="stat-card">
          <div>
            <div class="stat-label">${window.ELMS_API.escapeHtml(label)}</div>
            <div class="stat-value mt-1">${window.ELMS_API.escapeHtml(value)}</div>
          </div>
          <div class="stat-icon ${bg} ${color}">
            <i class="bi ${icon}"></i>
          </div>
        </div>
      </div>`;
  }

  function renderRecentTable(requests, targetId, showEmployee = true) {
    const el = document.getElementById(targetId);
    if (!el) return;
    const { escapeHtml, formatDate, statusBadge } = window.ELMS_API;
    if (!requests || requests.length === 0) {
      el.innerHTML = `<tr><td colspan="${showEmployee ? 6 : 5}" class="text-center text-muted py-4">No leave requests found yet.</td></tr>`;
      return;
    }
    el.innerHTML = requests
      .map(
        (r) => `
        <tr>
          ${showEmployee ? `<td><div class="fw-semibold">${escapeHtml(r.employeeName)}</div><div class="small text-muted">${escapeHtml(r.departmentName || r.employeeCode)}</div></td>` : ""}
          <td><span class="badge bg-light text-dark border">${escapeHtml(r.leaveTypeCode)}</span> ${escapeHtml(r.leaveTypeName)}</td>
          <td>${formatDate(r.fromDate)} – ${formatDate(r.toDate)}</td>
          <td class="fw-semibold">${r.totalDays}</td>
          <td>${statusBadge(r.status)}</td>
          <td class="text-muted small text-truncate" style="max-width:200px;" title="${escapeHtml(r.reason)}">${escapeHtml(r.reason)}</td>
        </tr>`
      )
      .join("");
  }

  return { statCard, renderRecentTable };
})();
