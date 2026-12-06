const availabilityApi = window.SakshamApi;

document.querySelector("#availability-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = availabilityApi.formObject(event.currentTarget);
  const result = document.querySelector("#availability-result");
  try {
    const data = await availabilityApi.request(`/api/availability/${encodeURIComponent(values.bloodGroup)}?component=${encodeURIComponent(values.component)}&units=${encodeURIComponent(values.units)}`);
    const requestSummary = `${availabilityApi.pretty(data.component)} · ${availabilityApi.pretty(data.bloodGroup)} · ${data.unitsRequested} unit(s)`;
    if (data.stockAvailable) {
      result.innerHTML = `<strong>Available in inventory</strong><br>${requestSummary}<br>The requested units are in stock.`;
    } else if (data.unitsAvailable > 0 && data.potentialDonorsAvailable) {
      result.innerHTML = `<strong>Partial inventory and potential matching donors available</strong><br>${requestSummary}<br>${data.unitsAvailable} unit(s) are in inventory; potential donor(s) may help meet the remaining need. A request can be submitted with the required authorization document. The blood bank will confirm suitability.`;
    } else if (data.unitsAvailable > 0) {
      const alternatives = data.alternativeBanks?.length
        ? data.alternativeBanks.map(availabilityApi.escapeHtml).join("<br>")
        : "Contact a nearby blood bank directly.";
      result.innerHTML = `<strong>Partial inventory available</strong><br>${requestSummary}<br>${data.unitsAvailable} unit(s) are in inventory, but there is no matching donor for the remaining need. A request can be submitted with the required authorization document. For additional units, try:<br>${alternatives}`;
    } else if (data.potentialDonorsAvailable) {
      result.innerHTML = `<strong>Not enough units in inventory</strong><br>${requestSummary}<br>Potential matching donor(s) are available. The blood bank will confirm suitability.`;
    } else {
      const alternatives = data.alternativeBanks?.length
        ? data.alternativeBanks.map(availabilityApi.escapeHtml).join("<br>")
        : "Contact a nearby blood bank directly.";
      result.innerHTML = `<strong>Not available in inventory or from matching donors</strong><br>${requestSummary}<br>Neither stock nor an available matching donor was found. Try these alternative blood banks:<br>${alternatives}`;
    }
    result.classList.remove("hidden");
  } catch (error) { availabilityApi.showNotice(error.message, "error"); }
});
availabilityApi.fillBloodGroups();
availabilityApi.fillBloodComponents();
