const api = window.SakshamApi;

function renderMilestone(count) {
  const target = document.querySelector("#milestone-message");
  const milestone = [50, 25].find((value) => count >= value);
  if (milestone) {
    target.innerHTML = `Thank you for reaching <strong>${milestone} recorded donations</strong>. Your generosity is extraordinary.`;
    return;
  }
  const next = count < 25 ? 25 : 50;
  target.textContent = count > 0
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
    renderMilestone(data.donationCount);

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
