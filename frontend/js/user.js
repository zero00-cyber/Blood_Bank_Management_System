const api = window.SakshamApi;

function renderMilestone(count, name) {
  const target = document.querySelector("#milestone-message");
  const tiers = [75, 50, 25];
  const milestone = tiers.find((value) => count >= value);
  if (milestone) {
    target.classList.remove("milestone-tier-25", "milestone-tier-50", "milestone-tier-75");
    target.classList.add("milestone-achieved");
    target.classList.add(`milestone-tier-${milestone}`);
    const rank = milestone === 75 ? "PLATINUM HONOREE" : milestone === 50 ? "GOLD HONOREE" : "BRONZE HONOREE";
    target.innerHTML = `<div class="milestone-achievement"><div class="milestone-achievement-count">${milestone}</div><div class="milestone-achievement-copy"><span class="milestone-showcase-tag">${rank} · BANK DONATION MILESTONE</span><strong>${api.escapeHtml(name)}</strong><p>Congratulations on completing your ${milestone}th donation with Saksham. Your generosity inspires others.</p></div></div>`;
    return;
  }
  target.classList.remove("milestone-achieved", "milestone-tier-25", "milestone-tier-50", "milestone-tier-75");
  const next = [25, 50, 75].find((value) => count < value);
  target.textContent = count > 0 && next
    ? `Thank you for every donation. ${next - count} more recorded donation${next - count === 1 ? "" : "s"} to your ${next}-donation milestone.`
    : "Every donation matters. Your bank will update your history after a donation is confirmed.";
}

async function loadDashboard() {
  try {
    const data = await api.request("/api/user/dashboard");
    document.querySelector("#welcome-name").textContent = data.fullName.split(" ")[0];
    document.querySelector("#profile-name").textContent = data.fullName;
    document.querySelector("#profile-email").textContent = data.email;
    document.querySelector("#profile-phone").textContent = data.phone;
    document.querySelector("#profile-blood-group").textContent = data.bloodGroup ? api.pretty(data.bloodGroup) : "Add donor details";
    document.querySelector("#profile-initials").textContent = data.fullName.split(/\s+/).slice(0, 2).map((part) => part[0]).join("").toUpperCase();
    document.querySelector("#donation-count").textContent = data.donationCount;
    document.querySelector("#last-donation").textContent = data.lastDonationDate ? new Date(`${data.lastDonationDate}T00:00:00`).toLocaleDateString() : "No donation recorded yet";
    renderMilestone(data.donationCount, data.fullName);

    const title = document.querySelector("#eligibility-title");
    const copy = document.querySelector("#eligibility-copy");
    if (!data.bloodGroup) {
      title.textContent = "Add your blood group to set up donor details";
      copy.textContent = "Availability helps the bank contact you; staff confirm eligibility at screening.";
    } else if (data.availability === "AVAILABLE") {
      title.textContent = "You’re marked available to be contacted";
      copy.textContent = `Blood group ${api.pretty(data.bloodGroup)} · donation eligibility is confirmed by bank staff.`;
    } else if (data.availability === "RECENTLY_DONATED") {
      title.textContent = "Your profile shows a recent donation";
      copy.textContent = "Thanks for giving. Follow the interval and advice given by your blood bank.";
    } else {
      title.textContent = "Your donor profile is currently unavailable";
      copy.textContent = "Update your donor status whenever you’re ready to be contacted.";
    }
  } catch (error) { api.showNotice(error.message, "error"); }
}

let installPrompt;
window.addEventListener("beforeinstallprompt", (event) => {
  event.preventDefault();
  installPrompt = event;
  document.querySelector("#install-app").classList.remove("hidden");
});
document.querySelector("#install-app").addEventListener("click", async () => {
  if (!installPrompt) return;
  installPrompt.prompt();
  await installPrompt.userChoice;
  installPrompt = null;
  document.querySelector("#install-app").classList.add("hidden");
});

if (api.requireRole("USER")) loadDashboard();
