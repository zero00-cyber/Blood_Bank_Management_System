const campsApi = window.SakshamApi;

function formatCampDate(camp) {
  return new Date(`${camp.date}T12:00:00`).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
}

function formatCampInvitation(camp) {
  const date = new Date(`${camp.date}T12:00:00`).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
  const time = new Date(`2000-01-01T${camp.time}`).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
  return `You're invited to ${camp.name}, a Saksham community blood donation camp. Join us at ${camp.address} on ${date} at ${time}. Give a little time, share a little hope, and be part of something meaningful.`;
}

async function loadCamps() {
  const target = document.querySelector("#admin-camps-list");
  try {
    const camps = await campsApi.request("/api/admin/camps");
    if (!camps.length) {
      target.className = "news-list list-empty";
      target.textContent = "No camp updates have been posted.";
      return;
    }
    target.className = "news-list";
    target.innerHTML = camps.map((camp) => {
      const date = new Date(`${camp.date}T12:00:00`);
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      const past = date < today;
      const isToday = date.getTime() === today.getTime();
      const time = new Date(`2000-01-01T${camp.time}`).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
      return `<article class="news-item camp-announcement${isToday ? " camp-announcement-today" : ""}">
        <div class="camp-date-stamp"><span>${campsApi.escapeHtml(date.toLocaleDateString("en-IN", { month: "short" }))}</span><strong>${date.getDate()}</strong><span>${date.getFullYear()}</span></div>
        <div class="camp-announcement-copy"><div class="camp-announcement-top"><span class="camp-tag">✦ SAKSHAM COMMUNITY</span><span class="camp-status">${past ? "PAST CAMP" : isToday ? "TODAY" : "UPCOMING"}</span></div>
        <h3>${campsApi.escapeHtml(camp.name)}</h3><p class="camp-invitation">${campsApi.escapeHtml(formatCampInvitation(camp))}</p>
        <div class="camp-details"><span><b>WHEN</b>${campsApi.escapeHtml(`${formatCampDate(camp)} · ${time}`)}</span><span><b>WHERE</b>${campsApi.escapeHtml(camp.address)}</span></div></div>
      </article>`;
    }).join("");
  } catch (error) { target.textContent = error.message; }
}

if (campsApi.requireRole("ADMIN")) {
  const form = document.querySelector("#camp-form");
  const dateInput = form.elements.date;
  dateInput.min = new Date().toLocaleDateString("en-CA");
  const preview = document.querySelector("#camp-message-preview");
  const updatePreview = () => {
    const values = campsApi.formObject(form);
    const date = values.date ? new Date(`${values.date}T00:00`).toLocaleDateString([], { dateStyle: "long" }) : "[date]";
    const time = values.time ? new Date(`2000-01-01T${values.time}`).toLocaleTimeString([], { timeStyle: "short" }) : "[time]";
    preview.textContent = values.name && values.address
      ? `You're invited to ${values.name}, a Saksham community blood donation camp. Join us at ${values.address} on ${date} at ${time}. Give a little time, share a little hope, and be part of something meaningful.`
      : "Add the camp name and address to draft the announcement.";
  };
  form.addEventListener("input", updatePreview);
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = form.querySelector("button[type='submit']");
    button.disabled = true;
    try {
      const camp = campsApi.formObject(form);
      await campsApi.request("/api/admin/camps", { method: "POST", body: JSON.stringify(camp) });
      form.reset();
      dateInput.min = new Date().toLocaleDateString("en-CA");
      updatePreview();
      campsApi.showNotice("The camp announcement is now visible on the home pages.");
      await loadCamps();
    } catch (error) { campsApi.showNotice(error.message, "error"); }
    finally { button.disabled = false; }
  });
  document.querySelector("#refresh-camps").addEventListener("click", loadCamps);
  loadCamps();
}
