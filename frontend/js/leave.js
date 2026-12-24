// Shared Leave UI helpers (decision modal, CSV export, balance bars)
window.ELMS_LEAVE = (function () {
  function renderBalanceCards(balances, targetId) {
    const el = document.getElementById(targetId);
    if (!el) return;
    const esc = window.ELMS_API.escapeHtml;
    if (!balances || balances.length === 0) {
      el.innerHTML = `<div class="col-12"><div class="alert alert-light border">No leave balances configured yet.</div></div>`;
      return;
    }

    el.innerHTML = balances
      .map((b) => {
        const isPaid = b.paid;
        const pct = isPaid && b.entitledDays > 0
          ? Math.min(100, Math.round(((Number(b.usedDays) + Number(b.pendingDays)) / Number(b.entitledDays)) * 100))
          : 0;
        const barColor = pct >= 85 ? "bg-danger" : pct >= 60 ? "bg-warning" : "bg-info";
        return `
          <div class="col-sm-6 col-xl-4">
            <div class="panel h-100">
              <div class="panel-body">
                <div class="d-flex justify-content-between align-items-start mb-2">
                  <div>
                    <span class="badge bg-primary-subtle text-primary fw-semibold mb-1">${esc(b.leaveTypeCode)}</span>
                    <h6 class="fw-bold mb-0">${esc(b.leaveTypeName)}</h6>
                  </div>
                  <span class="small ${isPaid ? "text-success" : "text-secondary"} fw-semibold">
                    ${isPaid ? "Paid" : "Unpaid"}
                  </span>
                </div>
                ${
                  isPaid
                    ? `
                  <div class="d-flex align-items-baseline gap-1 my-2">
                    <span class="fs-3 fw-bold text-dark">${b.availableDays}</span>
                    <span class="text-muted small">available / ${b.entitledDays} days</span>
                  </div>
                  <div class="progress balance-progress mb-2">
                    <div class="progress-bar ${barColor}" style="width:${pct}%"></div>
                  </div>
                  <div class="d-flex justify-content-between small text-muted">
                    <span>Used: <strong>${b.usedDays}</strong></span>
                    <span>Pending: <strong>${b.pendingDays}</strong></span>
                  </div>`
                    : `
                  <div class="d-flex align-items-baseline gap-1 my-2">
                    <span class="fs-3 fw-bold text-dark">${b.usedDays}</span>
                    <span class="text-muted small">days taken in ${b.leaveYear}</span>
                  </div>
                  <div class="small text-muted">Tracked separately without deducting paid leave balance.</div>`
                }
              </div>
            </div>
          </div>`;
      })
      .join("");
  }

  function exportRequestsCsv(requests, filename = "leave-report.csv") {
    const headers = [
      "ID",
      "Employee Code",
      "Employee Name",
      "Department",
      "Leave Type",
      "From Date",
      "To Date",
      "Days",
      "Status",
      "Reason",
      "Approver",
      "Comment",
    ];
    const csvCell = (val) => {
      const s = val === null || val === undefined ? "" : String(val);
      return `"${s.replace(/"/g, '""')}"`;
    };
    const rows = requests.map((r) =>
      [
        r.id,
        r.employeeCode,
        r.employeeName,
        r.departmentName || "",
        `${r.leaveTypeName} (${r.leaveTypeCode})`,
        r.fromDate,
        r.toDate,
        r.totalDays,
        r.status,
        r.reason,
        r.approvedByName || "",
        r.managerComment || "",
      ]
        .map(csvCell)
        .join(",")
    );
    const blob = new Blob([headers.join(",") + "\n" + rows.join("\n")], {
      type: "text/csv;charset=utf-8;",
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  }

  return { renderBalanceCards, exportRequestsCsv };
})();
