const communityApi = window.SakshamApi;

const demoMilestones = [
  { count: 25, name: "Aarav · Demo donor", story: "25 acts of generosity through Saksham. Thank you for showing up for the community." },
  { count: 50, name: "Riya · Demo donor", story: "50 recorded donations at Saksham. A remarkable record of care and commitment." },
  { count: 75, name: "Kabir · Demo donor", story: "75 recorded donations at Saksham. An extraordinary milestone for our donor community." },
];

let campDayTimer;

function localDateKey(date = new Date()) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function dateFromKey(dateKey) {
  const [year, month, day] = dateKey.split("-").map(Number);
  return new Date(year, month - 1, day);
}

function campInvitation(camp, dateLabel, timeLabel) {
  return `You're invited to ${camp.name}, a Saksham community blood donation camp. Join us at ${camp.address} on ${dateLabel} at ${timeLabel}. Give a little time, share a little hope, and be part of something meaningful.`;
}

function renderMilestones() {
  const target = document.querySelector("#donation-milestones");
  if (!target) return;

  target.classList.add("milestone-card-grid");
  const ranked = [...demoMilestones].sort((a, b) => b.count - a.count);
  target.innerHTML = ranked.map((item) => `<article class="milestone-showcase milestone-tier-${item.count}" aria-label="${item.count}-donation milestone">
    <span class="milestone-showcase-tag">DEMO SPOTLIGHT · BANK DONATIONS</span>
    <div class="milestone-showcase-count">${item.count}</div>
    <div class="milestone-showcase-unit">DONATIONS</div>
    <h3 class="milestone-showcase-name">${communityApi.escapeHtml(item.name)}</h3>
    <p>${communityApi.escapeHtml(item.story)}</p>
  </article>`).join("");
}

function renderCampDayAlert(camps) {
  const target = document.querySelector("#camp-day-alert");
  if (!target) return;

  const today = localDateKey();
  const todayCamps = camps.filter((camp) => camp.date === today);
  if (!todayCamps.length) {
    target.classList.add("hidden");
    target.innerHTML = "";
    return;
  }

  target.classList.remove("hidden");
  target.innerHTML = `<span class="camp-day-alert-mark" aria-hidden="true">✦</span><div class="camp-day-alert-copy">
    <span class="camp-day-alert-label">CAMP DAY · TODAY</span>
    <h2>${todayCamps.length === 1 ? "The blood donation camp is today" : "Blood donation camps are happening today"}</h2>
    ${todayCamps.map((camp) => `<p><strong>${communityApi.escapeHtml(camp.name)}</strong> · ${communityApi.escapeHtml(camp.time.slice(0, 5))} · ${communityApi.escapeHtml(camp.address)}</p>`).join("")}
  </div>`;

  const notificationKey = `saksham-camp-day-${today}`;
  let alreadyNotified = false;
  try {
    alreadyNotified = localStorage.getItem(notificationKey) === "shown";
  } catch (error) {
    // Desktop alerts can still be displayed if browser storage is disabled.
  }
  if ("Notification" in window && Notification.permission === "granted" && !alreadyNotified) {
    const firstCamp = todayCamps[0];
    const body = todayCamps.length === 1
      ? `${firstCamp.name} · ${firstCamp.time.slice(0, 5)} · ${firstCamp.address}`
      : `${todayCamps.length} camps are scheduled today. Open Saksham to see details.`;
    try {
      new Notification("Saksham camp day", { body, tag: notificationKey });
      try { localStorage.setItem(notificationKey, "shown"); } catch (error) { /* Alert already shown. */ }
    } catch (error) {
      // The in-app camp-day alert remains available if desktop notifications are blocked.
    }
  }
}

function scheduleCampDayAlert(camps) {
  window.clearTimeout(campDayTimer);
  const today = dateFromKey(localDateKey());
  const nextCampDay = camps.map((camp) => dateFromKey(camp.date))
    .filter((date) => date > today)
    .sort((a, b) => a - b)[0];
  if (!nextCampDay) return;

  const delay = Math.max(1000, nextCampDay.getTime() - Date.now());
  campDayTimer = window.setTimeout(() => {
    renderCampDayAlert(camps);
    scheduleCampDayAlert(camps);
  }, Math.min(delay, 2147480000));
}

function renderCamps(camps) {
  const targets = [document.querySelector("#public-camps"), document.querySelector("#user-camp-updates")].filter(Boolean);
  const today = localDateKey();
  targets.forEach((target) => {
    if (!camps.length) {
      target.innerHTML = '<article class="news-item"><span class="news-tag">CAMP UPDATES</span><h3>No upcoming camps</h3><p>New camp announcements will appear here when scheduled.</p></article>';
      return;
    }
    target.innerHTML = camps.map((camp) => {
      const date = dateFromKey(camp.date);
      const dateLabel = date.toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
      const [hours, minutes] = camp.time.split(":").map(Number);
      const timeLabel = new Date(2000, 0, 1, hours, minutes).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
      const isToday = camp.date === today;
      const reminderAction = target.id === "user-camp-updates"
        ? `<button class="camp-reminder-button" type="button">${"Notification" in window && Notification.permission === "granted" ? "Camp alerts enabled" : "Enable camp-day alert"}</button>`
        : "";
      return `<article class="news-item camp-announcement${isToday ? " camp-announcement-today" : ""}">
        <div class="camp-date-stamp"><span>${communityApi.escapeHtml(date.toLocaleDateString("en-IN", { month: "short" }))}</span><strong>${date.getDate()}</strong><span>${date.getFullYear()}</span></div>
        <div class="camp-announcement-copy">
          <div class="camp-announcement-top"><span class="camp-tag">✦ SAKSHAM COMMUNITY</span><span class="camp-status">${isToday ? "TODAY" : "UPCOMING"}</span></div>
          <h3>${communityApi.escapeHtml(camp.name)}</h3>
          <p class="camp-invitation">${communityApi.escapeHtml(campInvitation(camp, dateLabel, timeLabel))}</p>
          <div class="camp-details"><span><b>WHEN</b>${communityApi.escapeHtml(`${dateLabel} · ${timeLabel}`)}</span><span><b>WHERE</b>${communityApi.escapeHtml(camp.address)}</span></div>
          ${reminderAction}
        </div>
      </article>`;
    }).join("");
    target.querySelectorAll(".camp-reminder-button").forEach((button) => {
      if (!("Notification" in window)) {
        button.disabled = true;
        button.textContent = "In-app camp-day alert";
      } else if (Notification.permission === "denied" || Notification.permission === "granted") {
        button.disabled = true;
        if (Notification.permission === "denied") button.textContent = "Browser alerts blocked";
        if (Notification.permission === "granted") button.textContent = "Camp alerts enabled";
      }
      button.addEventListener("click", async () => {
        try {
          const permission = await Notification.requestPermission();
          if (permission === "granted") {
            button.textContent = "Camp alerts enabled";
            button.disabled = true;
            communityApi.showNotice("Camp-day alerts are enabled in this browser. The in-app alert will appear when you visit on camp day.");
            renderCampDayAlert(camps);
          } else {
            button.textContent = "Browser alerts blocked";
            button.disabled = true;
            communityApi.showNotice("Browser notifications are blocked. Camp updates will still appear in Saksham.", "info");
          }
        } catch (error) {
          communityApi.showNotice("This browser could not enable notifications. Camp updates will still appear in Saksham.", "info");
        }
      });
    });
  });
  renderCampDayAlert(camps);
  scheduleCampDayAlert(camps);
}

async function loadCommunity() {
  const donationCount = document.querySelector("#impact-donations");
  try {
    const [impact, camps] = await Promise.all([
      communityApi.request("/api/public/impact"),
      communityApi.request("/api/public/camps"),
    ]);
    if (donationCount) donationCount.textContent = Number(impact.bankDonations).toLocaleString();
    const units = document.querySelector("#impact-units");
    if (units) units.textContent = Number(impact.unitsProvidedByBank).toLocaleString();
    const members = document.querySelector("#impact-members");
    if (members) members.textContent = Number(impact.motivatedIndividuals).toLocaleString();
    renderCamps(camps || []);
  } catch (error) {
    if (donationCount) donationCount.textContent = "—";
    document.querySelectorAll("#public-camps, #user-camp-updates").forEach((target) => {
      target.innerHTML = `<p class="muted">Camp updates could not be loaded. ${communityApi.escapeHtml(error.message)}</p>`;
    });
  }
  renderMilestones();
}

loadCommunity();
