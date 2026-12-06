const api = window.SakshamApi;

async function checkStock(component, bloodGroup, units) {
  return api.request(`/api/availability/${encodeURIComponent(bloodGroup)}?component=${encodeURIComponent(component)}&units=${encodeURIComponent(units)}`);
}

async function loadMyRequests() {
  const target = document.querySelector("#my-requests");
  try {
    const rows = await api.request("/api/user/requests");
    if (!rows.length) {
      api.renderRows(target, rows, () => "", "No blood requests yet.");
      return;
    }
    const requestsWithDocuments = await Promise.all(rows.map(async (row) => {
      try {
        return { row, documents: await api.request(`/api/user/requests/${row.id}/documents`) };
      } catch {
        return { row, documents: [] };
      }
    }));
    target.className = "data-list";
    target.innerHTML = requestsWithDocuments.map(({ row, documents }) => `<article class="data-row request-tracking-row">
      <strong>Request #${row.id} · ${api.pretty(row.component)} · ${api.pretty(row.bloodGroup)}</strong><br>
      ${row.unitsRequested} unit(s) · ${api.escapeHtml(row.hospitalName)}<br>
      Status: ${api.pretty(row.status)} · ${new Date(row.createdAt).toLocaleDateString()}<br>
      ${documents.length
        ? `<span class="muted small">Authorization attached: ${api.escapeHtml(documents.map((document) => document.originalFilename).join(", "))}</span>`
        : `<span class="muted small">Authorization document missing</span>`}
    </article>`).join("");
  } catch (error) { api.showNotice(error.message, "error"); }
}

document.querySelector("#request-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const file = form.elements.file.files[0];
  if (!file) return api.showNotice("Attach the hospital authorization document before submitting.", "error");
  if (file && file.size > 10 * 1024 * 1024) return api.showNotice("The document must be 10 MB or smaller.", "error");

  const values = api.formObject(form);
  const request = {
    component: values.component,
    bloodGroup: values.bloodGroup,
    unitsRequested: Number(values.unitsRequested),
    hospitalName: values.hospitalName,
  };
  try {
    const stock = await checkStock(request.component, request.bloodGroup, request.unitsRequested);
    if (stock.unitsAvailable === 0 && !stock.potentialDonorsAvailable) {
      return api.showNotice("This blood type is not currently available in inventory and there are no potential donors to contact.", "error");
    }
    const payload = new FormData();
    payload.append("request", new Blob([JSON.stringify(request)], { type: "application/json" }));
    if (file) payload.append("file", file);
    const created = await api.request("/api/user/requests", { method: "POST", body: payload });
    form.reset();
    api.showNotice(`Request #${created.id} and its authorization document were submitted for staff review.`);
    await loadMyRequests();
  } catch (error) { api.showNotice(error.message, "error"); }
});

document.querySelector("#refresh-requests").addEventListener("click", loadMyRequests);
if (api.requireRole("USER")) {
  api.fillBloodComponents();
  const savedSuggestion = sessionStorage.getItem("saksham.request.formSuggestion");
  if (savedSuggestion) {
    try {
      const suggestion = JSON.parse(savedSuggestion);
      for (const name of ["component", "bloodGroup", "unitsRequested", "hospitalName"]) {
        const value = suggestion[name];
        const input = document.querySelector(`#request-form [name="${name}"]`);
        if (input && value !== null && value !== undefined && value !== "") input.value = String(value);
      }
      api.showNotice("The assistant added suggested values. Review them, attach the hospital authorization document, then submit.", "info");
    } catch { api.showNotice("The saved assistant suggestion could not be loaded. Please enter the details manually.", "error"); }
    sessionStorage.removeItem("saksham.request.formSuggestion");
  }
  loadMyRequests();
}
