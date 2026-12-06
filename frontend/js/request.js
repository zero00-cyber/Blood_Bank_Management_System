const api = window.SakshamApi;
const requestDocuments = new Map();

function fillRequestFields(suggestion) {
  for (const name of ["component", "bloodGroup", "unitsRequested", "hospitalName"]) {
    const value = suggestion[name];
    const input = document.querySelector(`#request-form [name="${name}"]`);
    if (input && value !== null && value !== undefined && value !== "") input.value = String(value);
  }
}

async function checkStock(component, bloodGroup, units) {
  return api.request(`/api/availability/${encodeURIComponent(bloodGroup)}?component=${encodeURIComponent(component)}&units=${encodeURIComponent(units)}`);
}

function requestProgressMessage(row) {
  if (row.status === "REJECTED") return "Staff rejected this request. Contact the blood bank for more information.";
  if (row.status === "FULFILLED") return "This request has been fulfilled.";
  if (row.status === "APPROVED") return `Staff accepted this request. ${Number(row.unitsAllocated || 0)} of ${Number(row.unitsRequested || 0)} unit(s) are allocated; the blood bank is arranging the units.`;
  if (Number(row.unitsAvailable || 0) >= Number(row.unitsRequested || 0)) {
    return "Inventory currently covers the requested units. Staff are reviewing the request.";
  }
  if (Number(row.donorUnitsRemaining || 0) === 0 && Number(row.donorUnitsCommitted || 0) > 0) {
    return "Matching donors have committed the remaining units. Staff will confirm the donations.";
  }
  if (Number(row.donorUnitsCommitted || 0) > 0) {
    return `Donors committed ${row.donorUnitsCommitted} unit(s); ${row.donorUnitsRemaining} more unit(s) still need a donor.`;
  }
  return row.status === "UNDER_REVIEW" ? "Staff are reviewing this request." : "Your request was received and is waiting for staff review.";
}

async function loadMyRequests({ refreshDocuments = true, quiet = false } = {}) {
  const target = document.querySelector("#my-requests");
  try {
    const rows = await api.request("/api/user/requests");
    if (!rows.length) {
      api.renderRows(target, rows, () => "", "No blood requests yet.");
      return;
    }
    if (refreshDocuments) {
      await Promise.all(rows.map(async (row) => {
        try { requestDocuments.set(row.id, await api.request(`/api/user/requests/${row.id}/documents`)); }
        catch { requestDocuments.set(row.id, []); }
      }));
    }
    target.className = "data-list";
    target.innerHTML = rows.map((row) => {
      const documents = requestDocuments.get(row.id) || [];
      return `<article class="data-row request-tracking-row">
      <strong>Request #${row.id} · ${api.pretty(row.component)} · ${api.pretty(row.bloodGroup)}</strong><br>
      ${row.unitsRequested} unit(s) · ${api.escapeHtml(row.hospitalName)}<br>
      Allocated to this request: ${Number(row.unitsAllocated || 0)} / ${Number(row.unitsRequested || 0)} unit(s)<br>
      Status: <strong>${api.pretty(row.status)}</strong> · ${new Date(row.createdAt).toLocaleDateString()}<br>
      ${api.escapeHtml(requestProgressMessage(row))}<br>
      ${documents.length
        ? `<span class="muted small">Authorization attached: ${api.escapeHtml(documents.map((document) => document.originalFilename).join(", "))}</span>`
        : `<span class="muted small">Authorization document missing</span>`}
    </article>`;
    }).join("");
  } catch (error) {
    if (!quiet) api.showNotice(error.message, "error");
  }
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
document.querySelector("#extract-request-letter").addEventListener("click", async (event) => {
  const form = document.querySelector("#request-form");
  const file = form.elements.file.files[0];
  const consent = form.elements.aiConsent.checked;
  const button = event.currentTarget;
  const status = document.querySelector("#letter-extraction-status");
  if (!file) return api.showNotice("Choose the hospital request letter first.", "error");
  if (file.size > 10 * 1024 * 1024) return api.showNotice("The document must be 10 MB or smaller.", "error");
  if (!consent) return api.showNotice("Tick the consent box before sending this sample letter to Gemini.", "error");

  const payload = new FormData();
  payload.append("file", file);
  payload.append("consent", "true");
  button.disabled = true;
  button.textContent = "Reading letter…";
  status.textContent = "Extracting only the request fields. Review every filled value before submitting.";
  try {
    const suggestion = await api.request("/api/user/assistant/request-letter", { method: "POST", body: payload });
    fillRequestFields(suggestion);
    const filled = [suggestion.component, suggestion.bloodGroup, suggestion.unitsRequested, suggestion.hospitalName]
      .filter((value) => value !== null && value !== undefined && value !== "").length;
    status.textContent = filled
      ? `Filled ${filled} field(s). Please check each value; anything unclear still needs to be entered manually.`
      : "No request details could be read clearly. Enter them manually; your document is still attached for submission.";
  } catch (error) {
    status.textContent = "Extraction did not work. You can still fill in the form manually.";
    api.showNotice(error.message, "error");
  } finally {
    button.disabled = false;
    button.textContent = "Fill from request letter";
  }
});
if (api.requireRole("USER")) {
  api.fillBloodComponents();
  const savedSuggestion = sessionStorage.getItem("saksham.request.formSuggestion");
  if (savedSuggestion) {
    try {
      const suggestion = JSON.parse(savedSuggestion);
      fillRequestFields(suggestion);
      api.showNotice("The assistant added suggested values. Review them, attach the hospital authorization document, then submit.", "info");
    } catch { api.showNotice("The saved assistant suggestion could not be loaded. Please enter the details manually.", "error"); }
    sessionStorage.removeItem("saksham.request.formSuggestion");
  }
  loadMyRequests();
  window.setInterval(() => {
    if (document.visibilityState === "visible") loadMyRequests({ refreshDocuments: false, quiet: true });
  }, 15000);
}
