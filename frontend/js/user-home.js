const api = window.SakshamApi;

function reasonOptions(gender) {
  const reasons = [
    ["UNAVAILABLE", "Unavailable right now"],
    ["RECENT_DONATION_ELSEWHERE", "Recently donated elsewhere"],
    ["ILLNESS", "Sick or experiencing symptoms"],
  ];
  if (gender === "FEMALE") reasons.push(["MENSTRUATING", "Currently menstruating"]);
  reasons.push(["OTHER", "Other"]);
  return reasons.map(([value, label]) => `<option value="${value}">${label}</option>`).join("");
}

function renderMatches(rows, gender) {
  const target = document.querySelector("#matching-requests");
  api.renderRows(target, rows, (row) => {
    let action = "";
    if (row.replied) {
      const message = row.accepted ? "You accepted this request." : `You declined: ${api.pretty(row.responseReason || "OTHER")}.`;
      action = `<p class="reply-confirmation">${message}</p>`;
    } else {
      action = `<form class="reply-form" data-id="${row.requestId}">
        <div class="row-actions"><button class="button button-primary accept-request" type="button">Accept</button><button class="button button-quiet show-decline" type="button">Decline</button></div>
        <div class="decline-fields hidden"><label>Reason for declining<select name="reason" required>${reasonOptions(gender)}</select></label>
          <label class="decline-date hidden">Date of recent donation<input name="donationDateElsewhere" type="date"></label>
          <label class="decline-other hidden">Please specify<textarea name="otherReason" maxlength="500" rows="2"></textarea></label>
          <button class="button button-outline" type="submit">Send decline</button></div>
      </form>`;
    }
      return `<article class="data-row match-row"><strong>${api.pretty(row.component)} · ${api.pretty(row.bloodGroup)} · ${row.donorUnitsRemaining} unit(s) still need a donor</strong><br>${Number(row.donorUnitsCommitted || 0)} unit(s) already committed · ${Number(row.unitsAvailable || 0)} in inventory<br>${api.escapeHtml(row.hospitalName)}<br><span class="muted">${api.pretty(row.status)} · ${new Date(row.createdAt).toLocaleDateString()}</span>${action}</article>`;
  }, "No active requests match your exact blood group, or your donor profile is currently unavailable.");

  target.querySelectorAll(".accept-request").forEach((button) => button.addEventListener("click", () => submitReply(button.closest(".reply-form"), true)));
  target.querySelectorAll(".show-decline").forEach((button) => button.addEventListener("click", () => {
    const form = button.closest(".reply-form");
    form.querySelector(".decline-fields").classList.remove("hidden");
    button.classList.add("hidden");
    form.querySelector('[name="reason"]').dispatchEvent(new Event("change"));
  }));
  target.querySelectorAll('[name="reason"]').forEach((select) => select.addEventListener("change", () => {
    const form = select.closest(".reply-form");
    const recent = select.value === "RECENT_DONATION_ELSEWHERE";
    const other = select.value === "OTHER";
    const dateLabel = form.querySelector(".decline-date");
    const otherLabel = form.querySelector(".decline-other");
    dateLabel.classList.toggle("hidden", !recent);
    dateLabel.querySelector("input").required = recent;
    otherLabel.classList.toggle("hidden", !other);
    otherLabel.querySelector("textarea").required = other;
  }));
  target.querySelectorAll(".reply-form").forEach((form) => form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const values = api.formObject(form);
    await submitReply(form, false, values);
  }));
}

async function submitReply(form, accepted, values = {}) {
  const button = form.querySelector(accepted ? ".accept-request" : 'button[type="submit"]');
  button.disabled = true;
  try {
    await api.request(`/api/user/matches/${form.dataset.id}/reply`, {
      method: "POST",
      body: JSON.stringify(accepted ? { accepted: true } : {
        accepted: false,
        reason: values.reason,
        otherReason: values.otherReason || null,
        donationDateElsewhere: values.donationDateElsewhere || null,
      }),
    });
    api.showNotice(accepted ? "Thanks. The bank may contact you about this request." : "Your response was recorded and your availability was updated.");
    await loadHome();
  } catch (error) {
    api.showNotice(error.message, "error");
    button.disabled = false;
  }
}

async function loadHome({ quiet = false } = {}) {
  try {
    const data = await api.request("/api/user/dashboard");
    document.querySelector("#welcome-name").textContent = data.fullName.split(" ")[0];
    renderMatches(data.matchingRequests || [], data.gender);
  } catch (error) {
    if (!quiet) api.showNotice(error.message, "error");
  }
}

document.querySelector("#refresh-home").addEventListener("click", loadHome);
if (api.requireRole("USER")) {
  loadHome();
  window.setInterval(() => {
    if (document.visibilityState === "visible") loadHome({ quiet: true });
  }, 15000);
}
