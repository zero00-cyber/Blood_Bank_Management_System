const api = window.SakshamApi;
const allowedTransitions = {
  SUBMITTED: ["UNDER_REVIEW", "REJECTED"],
  UNDER_REVIEW: ["APPROVED", "REJECTED"],
  APPROVED: ["FULFILLED"],
  REJECTED: [],
  FULFILLED: [],
};

async function loadInventory() {
  try {
    const rows = await api.request("/api/admin/inventory");
    api.renderRows(
      document.querySelector("#inventory-list"),
      rows,
      (row) => `<article class="data-row"><strong>${api.pretty(row.component)} · ${api.pretty(row.bloodGroup)}</strong><br>${row.unitsAvailable} unit(s) available</article>`,
      "No inventory records found.",
    );
  } catch (error) {
    api.showNotice(error.message, "error");
  }
}

async function loadAdminRequests() {
  try {
    const rows = await api.request("/api/admin/requests");
    api.renderRows(
      document.querySelector("#admin-requests"),
      rows,
      (row) => {
        const nextStatuses = allowedTransitions[row.status] || [];
        const actions = nextStatuses.length
          ? `<div class="row-actions"><select class="next-status" aria-label="New status">${nextStatuses.map((status) => `<option value="${status}">${api.pretty(status)}</option>`).join("")}</select><button class="button button-outline update-status" data-id="${row.id}" type="button">Update status</button></div>`
          : "";
        return `<article class="data-row"><strong>Request #${row.id} · ${api.pretty(row.component)} · ${api.pretty(row.bloodGroup)}</strong><br>${row.unitsRequested} unit(s) · ${api.escapeHtml(row.hospitalName)}<br>Requester: ${api.escapeHtml(row.requesterName)} · ${api.escapeHtml(row.requesterEmail)}<br>Status: ${api.pretty(row.status)}${actions}</article>`;
      },
      "No requests to review.",
    );

    document.querySelectorAll(".update-status").forEach((button) => {
      button.addEventListener("click", async () => {
        const status = button.parentElement.querySelector(".next-status").value;
        try {
          await api.request(`/api/admin/requests/${button.dataset.id}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status }),
          });
          api.showNotice(`Request #${button.dataset.id} updated.`);
          await loadAdminRequests();
        } catch (error) {
          api.showNotice(error.message, "error");
        }
      });
    });
  } catch (error) {
    api.showNotice(error.message, "error");
  }
}

document.querySelector("#refresh-inventory").addEventListener("click", loadInventory);
document.querySelector("#refresh-admin-requests").addEventListener("click", loadAdminRequests);

document.querySelector("#inventory-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = api.formObject(event.currentTarget);
  try {
    await api.request(`/api/admin/inventory/component/${encodeURIComponent(values.component)}/${encodeURIComponent(values.bloodGroup)}`, {
      method: "PUT",
      body: JSON.stringify({ unitsAvailable: Number(values.unitsAvailable) }),
    });
    api.showNotice("Inventory updated.");
    await loadInventory();
  } catch (error) {
    api.showNotice(error.message, "error");
  }
});

if (api.requireRole("ADMIN")) {
  loadInventory();
  loadAdminRequests();
}
