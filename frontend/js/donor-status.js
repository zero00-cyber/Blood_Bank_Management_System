const api = window.SakshamApi;
const form = document.querySelector("#donor-form");
const dateWrap = document.querySelector("#donation-date-wrap");
const donationSummary = document.querySelector("#donation-summary");

function syncDonationDate() {
  const needed = form.elements.availability.value === "RECENTLY_DONATED";
  dateWrap.classList.toggle("hidden", !needed);
  form.elements.lastDonationDate.required = needed;
}

form.elements.availability.addEventListener("change", syncDonationDate);
form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = api.formObject(form);
  if (!values.lastDonationDate) delete values.lastDonationDate;
  try {
    await api.request("/api/user/donor-profile", { method: "PUT", body: JSON.stringify(values) });
    api.showNotice("Your donor availability was updated.");
    syncDonationDate();
  } catch (error) { api.showNotice(error.message, "error"); }
});

if (api.requireRole("USER")) {
  Promise.all([
    api.request("/api/user/donor-profile").catch(() => null),
    api.request("/api/user/dashboard"),
  ]).then(([donor, profile]) => {
    api.fillBloodGroups();
    if (donor) {
      form.elements.bloodGroup.value = donor.bloodGroup;
      form.elements.availability.value = donor.availability;
      form.elements.lastDonationDate.value = donor.lastDonationDate || "";
      donationSummary.textContent = `Bank donations: ${Number(donor.bankDonationCount || 0)} · Last donation: ${donor.lastDonationDate ? new Date(`${donor.lastDonationDate}T00:00:00`).toLocaleDateString() : "Not recorded"}`;
    }
    if (profile.gender) form.elements.gender.value = profile.gender;
    if (profile.bloodGroup) {
      form.elements.bloodGroup.value = profile.bloodGroup;
    }
    syncDonationDate();
  }).catch((error) => api.showNotice(error.message, "error"));
}
