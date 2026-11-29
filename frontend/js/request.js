const api = window.SakshamApi;

async function checkStock(component, bloodGroup, units) {
  return api.request(`/api/availability/${encodeURIComponent(bloodGroup)}?component=${encodeURIComponent(component)}&units=${encodeURIComponent(units)}`);
}

async function loadMyRequests() {
  const target = document.querySelector("#my-requests");
  try {
    const rows = await api.request("/api/user/requests");
    api.renderRows(target, rows, (row) => `<article class="data-row"><strong>Request #${row.id} · ${api.pretty(row.component)} · ${api.pretty(row.bloodGroup)}</strong><br>${row.unitsRequested} unit(s) · ${api.escapeHtml(row.hospitalName)}<br>Status: ${api.pretty(row.status)} · ${new Date(row.createdAt).toLocaleDateString()}</article>`, "No blood requests yet.");
  } catch (error) { api.showNotice(error.message, "error"); }
}

document.querySelector("#request-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const file = form.elements.file.files[0];
  if (!file) return api.showNotice("Attach the hospital authorization or requisition document.", "error");
  if (file.size > 10 * 1024 * 1024) return api.showNotice("The document must be 10 MB or smaller.", "error");

  const values = api.formObject(form);
  const request = {
    component: values.component,
    bloodGroup: values.bloodGroup,
    unitsRequested: Number(values.unitsRequested),
    hospitalName: values.hospitalName,
  };
  try {
    const stock = await checkStock(request.component, request.bloodGroup, request.unitsRequested);
    if (stock.stockAvailable) {
      return api.showNotice("The requested units are in stock, so the request was not sent. Please contact the blood bank.", "info");
    }
    const payload = new FormData();
    payload.append("request", new Blob([JSON.stringify(request)], { type: "application/json" }));
    payload.append("file", file);
    const created = await api.request("/api/user/requests", { method: "POST", body: payload });
    form.reset();
    api.showNotice(`Request #${created.id} and its document were submitted for staff review.`);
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
      api.showNotice("The assistant added suggested values. Review them, attach the hospital document, and submit when ready.", "info");
    } catch { api.showNotice("The saved assistant suggestion could not be loaded. Please enter the details manually.", "error"); }
    sessionStorage.removeItem("saksham.request.formSuggestion");
  }
  loadMyRequests();
}
