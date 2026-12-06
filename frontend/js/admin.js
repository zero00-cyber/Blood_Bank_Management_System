(() => {
  const api = window.SakshamApi;
  const allowedTransitions = {
    SUBMITTED: ["UNDER_REVIEW", "REJECTED"],
    UNDER_REVIEW: ["APPROVED", "REJECTED"],
    APPROVED: ["FULFILLED"],
    REJECTED: [],
    FULFILLED: [],
  };

  let inventoryRows = [];
  let requestRows = [];
  let activeInventoryComponent = "WHOLE_BLOOD";

  async function loadInventory() {
    const target = document.querySelector("#inventory-list");
    if (target) {
      target.className = "inventory-grid list-empty";
      target.textContent = "Loading inventory…";
    }
    try {
      inventoryRows = await api.request("/api/admin/inventory");
      const unitsStat = document.querySelector("#stat-inventory-units");
      if (unitsStat) unitsStat.textContent = inventoryRows
        .reduce((total, row) => total + Number(row.unitsAvailable || 0), 0);
      if (target) renderInventory();
      renderStats();
    } catch (error) {
      if (target) {
        target.className = "list-empty";
        target.textContent = error.message;
      }
    }
  }

  function renderInventory() {
    const target = document.querySelector("#inventory-list");
    if (!target) return;
    const rows = inventoryRows.filter((row) => row.component === activeInventoryComponent);

    if (!rows.length) {
      target.className = "list-empty";
      target.textContent = `No ${api.pretty(activeInventoryComponent).toLowerCase()} inventory records found.`;
      return;
    }

    target.className = "inventory-grid";
    target.innerHTML = rows.map((row) => {
      const units = Number(row.unitsAvailable || 0);
      const levelClass = units === 0 ? "stock-empty" : units <= 2 ? "stock-low" : "stock-ready";
      return `<article class="inventory-card ${levelClass}">
        <div><span class="inventory-component">${api.escapeHtml(api.pretty(row.component))}</span><h3>${api.escapeHtml(api.pretty(row.bloodGroup))}</h3></div>
        <strong class="inventory-units">${units}<small> units</small></strong>
        <button class="button button-quiet edit-stock" data-component="${api.escapeHtml(row.component)}" data-group="${api.escapeHtml(row.bloodGroup)}" data-units="${units}" type="button">Add received units</button>
      </article>`;
    }).join("");

    target.querySelectorAll(".edit-stock").forEach((button) => {
      button.addEventListener("click", () => {
        const dialog = document.querySelector("#receive-stock-dialog");
        const form = document.querySelector("#receive-stock-form");
        const selectedInventoryItem = {
          component: button.dataset.component,
          bloodGroup: button.dataset.group,
          unitsAvailable: Number(button.dataset.units),
        };
        form.elements.component.value = selectedInventoryItem.component;
        form.elements.bloodGroup.value = selectedInventoryItem.bloodGroup;
        form.elements.unitsAdded.value = "";
        document.querySelector("#receive-stock-title").textContent = `${api.pretty(selectedInventoryItem.component)} · ${api.pretty(selectedInventoryItem.bloodGroup)}`;
        document.querySelector("#receive-current-units").textContent = selectedInventoryItem.unitsAvailable;
        dialog.showModal();
        form.elements.unitsAdded.focus();
      });
    });
  }

  async function loadAdminRequests() {
    const target = document.querySelector("#admin-requests");
    if (target) {
      target.className = "admin-card-list list-empty";
      target.textContent = "Loading requests…";
    }
    try {
      requestRows = await api.request("/api/admin/requests");
      if (target) renderRequests();
      renderStats();
    } catch (error) {
      if (target) {
        target.className = "list-empty";
        target.textContent = error.message;
      }
    }
  }

  function renderRequests() {
    const target = document.querySelector("#admin-requests");
    if (!target) return;
    const status = document.querySelector("#request-status-filter")?.value || "ACTIVE";
    const query = document.querySelector("#request-search")?.value.trim().toLowerCase() || "";
    const rows = [...requestRows]
      .filter((row) => status === "ALL"
        || (status === "ACTIVE" && row.status !== "REJECTED" && row.status !== "FULFILLED")
        || row.status === status)
      .filter((row) => [row.id, row.requesterName, row.requesterEmail, row.hospitalName]
        .some((value) => String(value || "").toLowerCase().includes(query)))
      .sort((first, second) => new Date(second.createdAt) - new Date(first.createdAt));

    if (!rows.length) {
      target.className = "admin-card-list list-empty";
      target.textContent = requestRows.length ? "No requests match these filters." : "No active blood requests to review.";
      return;
    }

    target.className = "admin-card-list";
    target.innerHTML = rows.map((row) => requestCard(row)).join("");
    attachRequestActions(target);
  }

  function requestCard(row) {
    const transitions = allowedTransitions[row.status] || [];
    const statusActions = transitions.length
      ? `<div class="admin-action-group"><label class="inline-status">Change status<select class="next-status" aria-label="New status">${transitions.map((next) => `<option value="${next}">${api.pretty(next)}</option>`).join("")}</select></label><button class="button button-primary update-status" data-id="${row.id}" type="button">Save status</button></div>`
      : `<p class="muted small">This request is closed.</p>`;
    return `<article class="admin-request-card">
      <div class="request-card-heading"><div><p class="eyebrow">REQUEST #${row.id} · ${api.pretty(row.component)}</p><h3>${api.pretty(row.bloodGroup)} <span>· ${row.unitsRequested} unit(s)</span></h3></div><span class="status-pill status-${row.status.toLowerCase()}">${api.pretty(row.status)}</span></div>
      <div class="request-detail-grid"><div><span>Requester</span><strong>${api.escapeHtml(row.requesterName)}</strong><a href="mailto:${encodeURIComponent(row.requesterEmail || "")}">${api.escapeHtml(row.requesterEmail)}</a><small>${api.escapeHtml(row.requesterPhone || "")}</small></div><div><span>Hospital</span><strong>${api.escapeHtml(row.hospitalName)}</strong><small>Submitted ${row.createdAt ? new Date(row.createdAt).toLocaleString() : "date unavailable"}</small></div></div>
      <p class="request-unit-progress">Free inventory: ${Number(row.unitsAvailable || 0)} · Allocated to this request: ${Number(row.unitsAllocated || 0)} / ${row.unitsRequested} unit(s)${row.component === "WHOLE_BLOOD" ? ` · Donors committed: ${Number(row.donorUnitsCommitted || 0)} · Still needed from donors: ${Number(row.donorUnitsRemaining || 0)}` : " · Donor matching is not used for this component"}</p>
      <div class="request-card-actions">${statusActions}<button class="button button-outline toggle-documents" data-id="${row.id}" type="button" aria-expanded="false">Review documents</button>${row.component === "WHOLE_BLOOD" && (row.status === "SUBMITTED" || row.status === "UNDER_REVIEW" || row.status === "APPROVED") ? `<button class="button button-outline toggle-outreach" data-id="${row.id}" data-group="${row.bloodGroup}" type="button" aria-expanded="false">Donor follow-up</button>` : ""}</div>
      <div id="documents-${row.id}" class="document-panel hidden" aria-live="polite"></div>
      ${row.component === "WHOLE_BLOOD" && (row.status === "SUBMITTED" || row.status === "UNDER_REVIEW" || row.status === "APPROVED") ? `<div id="outreach-${row.id}" class="document-panel hidden" aria-live="polite"></div>` : ""}
    </article>`;
  }

  function attachRequestActions(target) {
    target.querySelectorAll(".update-status").forEach((button) => {
      button.addEventListener("click", async () => {
        const status = button.parentElement.querySelector(".next-status").value;
        button.disabled = true;
        try {
          await api.request(`/api/admin/requests/${button.dataset.id}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status }),
          });
        api.showNotice(`Request #${button.dataset.id} updated. The request page refreshes automatically; email updates are sent when SMTP is configured.`);
          await loadAdminRequests();
        } catch (error) {
          button.disabled = false;
          api.showNotice(error.message || "The request status could not be updated. Check the authorization document review and try again.", "error");
        }
      });
    });

    target.querySelectorAll(".toggle-documents").forEach((button) => {
      button.addEventListener("click", async () => {
        const panel = document.querySelector(`#documents-${button.dataset.id}`);
        if (!panel.classList.contains("hidden")) {
          panel.classList.add("hidden");
          button.setAttribute("aria-expanded", "false");
          return;
        }
        panel.classList.remove("hidden");
        button.setAttribute("aria-expanded", "true");
        await loadDocuments(button.dataset.id, panel);
      });
    });

    target.querySelectorAll(".toggle-outreach").forEach((button) => {
      button.addEventListener("click", async () => {
        const panel = document.querySelector(`#outreach-${button.dataset.id}`);
        if (!panel.classList.contains("hidden")) {
          panel.classList.add("hidden");
          button.setAttribute("aria-expanded", "false");
          return;
        }
        panel.classList.remove("hidden");
        button.setAttribute("aria-expanded", "true");
        await loadOutreach(button.dataset.id, button.dataset.group, panel);
      });
    });
  }

  async function loadDocuments(requestId, panel) {
    panel.className = "document-panel";
    panel.textContent = "Loading documents…";
    try {
      const documents = await api.request(`/api/admin/requests/${requestId}/documents`);
      if (!documents.length) {
        panel.className = "document-panel list-empty";
        panel.textContent = "No authorization document is attached to this request.";
        return;
      }
      panel.className = "document-panel";
      panel.innerHTML = documents.map((document) => {
        const pending = document.reviewStatus === "PENDING";
        return `<article class="document-row"><div><strong>${api.escapeHtml(document.originalFilename)}</strong><span>${api.escapeHtml(document.contentType)} · Uploaded ${document.uploadedAt ? new Date(document.uploadedAt).toLocaleString() : "date unavailable"}</span><span class="status-pill status-${document.reviewStatus.toLowerCase()}">${api.pretty(document.reviewStatus)}</span></div><div class="document-actions"><button class="button button-quiet download-document" data-id="${document.id}" type="button">Download</button>${pending ? `<button class="button button-outline review-document" data-id="${document.id}" data-status="ACCEPTED" data-request="${requestId}" type="button">Accept document</button><button class="button button-danger review-document" data-id="${document.id}" data-status="REJECTED" data-request="${requestId}" type="button">Reject document</button>` : ""}</div></article>`;
      }).join("");

      panel.querySelectorAll(".download-document").forEach((button) => {
        button.addEventListener("click", async () => {
          button.disabled = true;
          try {
            await api.download(`/api/admin/requests/documents/${button.dataset.id}/file`);
          } catch (error) {
            api.showNotice(error.message, "error");
          } finally {
            button.disabled = false;
          }
        });
      });

      panel.querySelectorAll(".review-document").forEach((button) => {
        button.addEventListener("click", async () => {
          button.disabled = true;
          try {
            await api.request(`/api/admin/requests/documents/${button.dataset.id}/review`, {
              method: "PATCH",
              body: JSON.stringify({ status: button.dataset.status }),
            });
            api.showNotice(`Document marked ${button.dataset.status.toLowerCase()}.`);
            await loadDocuments(button.dataset.request, panel);
          } catch (error) {
            button.disabled = false;
            api.showNotice(error.message, "error");
          }
        });
      });
    } catch (error) {
      panel.className = "document-panel list-empty";
      panel.textContent = error.message;
    }
  }

  async function loadDonors(bloodGroup) {
    const target = document.querySelector("#admin-donors");
    if (!target) return;
    target.className = "admin-card-list list-empty";
    target.textContent = "Loading donor records…";
    try {
      const donors = await api.request(`/api/admin/donors?bloodGroup=${encodeURIComponent(bloodGroup)}`);
      if (!donors.length) {
        target.textContent = `No donor records found for ${api.pretty(bloodGroup)}.`;
        return;
      }
      target.className = "admin-card-list donor-list";
      target.innerHTML = donors.map((donor) => `<article class="donor-card">
        <div><p class="eyebrow">${api.pretty(donor.bloodGroup)}</p><h3>${api.escapeHtml(donor.fullName)}</h3><span class="status-pill status-${donor.availability.toLowerCase()}">${api.pretty(donor.availability)}</span></div>
        <div class="donor-contact"><a href="mailto:${encodeURIComponent(donor.email)}">${api.escapeHtml(donor.email)}</a><a href="tel:${encodeURIComponent(donor.phone)}">${api.escapeHtml(donor.phone)}</a><small>Last donation: ${donor.lastDonationDate ? new Date(`${donor.lastDonationDate}T00:00:00`).toLocaleDateString() : "Not recorded"}</small><small>Bank donations: ${Number(donor.bankDonationCount || 0)}</small></div>
      </article>`).join("");
    } catch (error) {
      target.className = "list-empty";
      target.textContent = error.message;
    }
  }

  async function loadOutreach(requestId, bloodGroup, panel) {
    panel.className = "document-panel";
    panel.textContent = "Loading matching donors and follow-up history…";
    try {
      const [pledges, history] = await Promise.all([
        api.request(`/api/admin/requests/${requestId}/donor-outreach/pledges`),
        api.request(`/api/admin/requests/${requestId}/donor-outreach`),
      ]);
      panel.innerHTML = `${pledges.length ? `<form class="outreach-form stack-form" data-request-id="${requestId}">
        <h3>Confirm an accepted donor</h3>
        <label>Donor who accepted<select name="donorProfileId" required>${pledges.map((donor) => `<option value="${donor.donorProfileId}">${api.escapeHtml(donor.donorName)} · ${api.escapeHtml(donor.donorPhone)}</option>`).join("")}</select></label>
        <div class="outreach-checks"><label><input type="checkbox" name="contacted"> Donor contacted</label><label><input type="checkbox" name="screened"> Screening completed</label><label><input type="checkbox" name="donationCompleted"> Donation completed</label></div>
        <label class="outreach-unable"><input type="checkbox" name="unableToDonate"> Donor could not donate; reopen this unit for matching</label>
        <label>Staff notes (optional)<textarea name="notes" rows="2" maxlength="500"></textarea></label>
        <button class="button button-primary" type="submit">Save follow-up</button>
        <p class="muted small">A completed donation adds one unit to inventory. Marking a donor unable to donate releases their commitment so the remaining unit can be offered again.</p>
      </form>` : `<p class="list-empty">No active donor commitments to follow up. ${Number(requestRows.find((row) => row.id === Number(requestId))?.donorUnitsRemaining || 0)} unit(s) remain open for matching.</p>`}
      <div class="outreach-history"><h3>Previous follow-up</h3>${history.length ? history.map((item) => `<article class="outreach-history-row"><strong>${api.escapeHtml(item.donorName)}</strong><span>${item.contacted ? "Contacted" : "Not contacted"} · ${item.screened ? "Screened" : "Not screened"} · ${item.donationCompleted ? "Donation recorded" : "No donation recorded"}</span><small>${api.escapeHtml(item.notes || "No notes")} · ${item.updatedAt ? new Date(item.updatedAt).toLocaleString() : ""}</small></article>`).join("") : `<p class="muted small">No donor follow-up has been recorded.</p>`}</div>`;

      const form = panel.querySelector(".outreach-form");
      form?.querySelector('[name="donationCompleted"]')?.addEventListener("change", (event) => {
        if (event.currentTarget.checked) form.elements.unableToDonate.checked = false;
      });
      form?.querySelector('[name="unableToDonate"]')?.addEventListener("change", (event) => {
        if (event.currentTarget.checked) form.elements.donationCompleted.checked = false;
      });
      form?.addEventListener("submit", async (event) => {
        event.preventDefault();
        if (form.dataset.submitting === "true") return;
        const data = new FormData(form);
        const button = form.querySelector('button[type="submit"]');
        const donationCompleted = data.has("donationCompleted");
        if (donationCompleted && (!data.has("contacted") || !data.has("screened"))) {
          api.showNotice("Before recording a donation, mark the donor contacted and confirm screening is complete.", "error");
          return;
        }
        form.dataset.submitting = "true";
        form.querySelectorAll("input, select, textarea, button").forEach((field) => { field.disabled = true; });
        button.textContent = "Saving follow-up…";
        button.disabled = true;
        try {
          await api.request(`/api/admin/requests/${requestId}/donor-outreach`, {
            method: "POST",
            body: JSON.stringify({
              donorProfileId: Number(data.get("donorProfileId")),
              contacted: data.has("contacted"),
              screened: data.has("screened"),
              donationCompleted,
              unableToDonate: data.has("unableToDonate"),
              notes: data.get("notes") || null,
            }),
          });
          api.showNotice("Donor follow-up recorded.");
          await loadOutreach(requestId, bloodGroup, panel);
        } catch (error) {
          form.dataset.submitting = "false";
          form.querySelectorAll("input, select, textarea, button").forEach((field) => { field.disabled = false; });
          button.textContent = "Save follow-up";
          button.disabled = false;
          api.showNotice(error.message, "error");
        }
      });
    } catch (error) {
      panel.className = "document-panel list-empty";
      panel.textContent = error.message;
    }
  }

  function renderStats() {
    const total = document.querySelector("#stat-total-requests");
    const pending = document.querySelector("#stat-pending");
    if (total) total.textContent = requestRows.length;
    if (pending) pending.textContent = requestRows
      .filter((row) => row.status === "SUBMITTED" || row.status === "UNDER_REVIEW").length;
  }

  document.querySelector("#refresh-inventory")?.addEventListener("click", loadInventory);
  document.querySelector("#refresh-admin-requests")?.addEventListener("click", loadAdminRequests);
  document.querySelector("#request-search")?.addEventListener("input", renderRequests);
  document.querySelector("#request-status-filter")?.addEventListener("change", renderRequests);

  document.querySelectorAll(".inventory-tab").forEach((tab) => {
    tab.addEventListener("click", () => {
      activeInventoryComponent = tab.dataset.component;
      document.querySelectorAll(".inventory-tab").forEach((item) => {
        const selected = item === tab;
        item.classList.toggle("active", selected);
        item.setAttribute("aria-pressed", String(selected));
      });
      renderInventory();
    });
  });

  document.querySelector("#receive-stock-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const values = api.formObject(form);
    const button = form.querySelector('button[type="submit"]');
    button.disabled = true;
    try {
      const updated = await api.request(`/api/admin/inventory/component/${encodeURIComponent(values.component)}/${encodeURIComponent(values.bloodGroup)}/receive`, {
        method: "POST",
        body: JSON.stringify({ unitsAdded: Number(values.unitsAdded) }),
      });
      document.querySelector("#receive-stock-dialog").close();
      api.showNotice(`Added ${Number(values.unitsAdded)} units. ${api.pretty(values.component)} · ${api.pretty(values.bloodGroup)} now has ${updated.unitsAvailable} units.`);
      await loadInventory();
    } catch (error) {
      api.showNotice(error.message, "error");
    } finally {
      button.disabled = false;
    }
  });

  document.querySelector("#cancel-receive-stock")?.addEventListener("click", () => {
    document.querySelector("#receive-stock-dialog").close();
  });

  document.querySelector("#donor-search-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    await loadDonors(event.currentTarget.elements.bloodGroup.value);
  });

  async function loadEmailNotificationStatus() {
    const target = document.querySelector("#email-notification-status");
    if (!target) return;
    try {
      const status = await api.request("/api/admin/notifications/email-status");
      target.textContent = status.message;
      target.className = `muted small ${status.ready ? "email-ready" : "email-not-ready"}`;
    } catch (error) {
      target.textContent = `Could not check email setup: ${error.message}`;
    }
  }

  if (api.requireRole("ADMIN")) {
    if (document.querySelector("#inventory-list") || document.querySelector("#stat-inventory-units")) loadInventory();
    if (document.querySelector("#admin-requests") || document.querySelector("#stat-total-requests")) loadAdminRequests();
    loadEmailNotificationStatus();
  }
})();
