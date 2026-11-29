(() => {
  const assistantApi = window.SakshamApi;

  document.querySelectorAll("[data-assistant]").forEach((container) => {
    const formMode = container.dataset.assistantMode === "REQUEST_FORM";
    const heading = formMode ? "Need help with a request?" : "Ask the Saksham assistant";
    const intro = formMode
      ? "Tell me the component, blood group, units, and hospital name. I can pick out those values for you to review. The authorization document is reviewed by staff. Do not enter patient names or other private details."
      : "Ask general questions about blood donation, the site, or how to get started.";
    const placeholder = formMode
      ? "Example: Whole blood, O+, 2 units, ABC Hospital — help me fill the form"
      : "For example: What should I know before donating blood?";

    container.innerHTML = `
      <div class="section-heading"><div><p class="eyebrow">SAKSHAM ASSISTANT</p><h2>${heading}</h2></div></div>
      <p class="muted">${intro}</p>
      <form class="assistant-form stack-form">
        <label for="assistant-message-${formMode ? "user" : "public"}">Your question
          <textarea id="assistant-message-${formMode ? "user" : "public"}" name="message" rows="3" maxlength="1500" required placeholder="${placeholder}"></textarea>
        </label>
        <button class="button button-primary" type="submit">Ask</button>
      </form>
      <div class="assistant-answer hidden" aria-live="polite"></div>
      <div class="assistant-actions hidden"></div>
      <p class="muted small assistant-disclaimer">General information only. The assistant cannot determine eligibility, treatment, compatibility, or approve documents. Questions sent to Gemini may be used to generate a reply; do not include private information.</p>
    `;

    const form = container.querySelector(".assistant-form");
    const answer = container.querySelector(".assistant-answer");
    const actions = container.querySelector(".assistant-actions");
    const button = form.querySelector("button");

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const message = new FormData(form).get("message").trim();
      if (!message) return;

      button.disabled = true;
      button.textContent = "Thinking…";
      answer.textContent = "";
      answer.classList.remove("hidden");
      actions.innerHTML = "";
      actions.classList.add("hidden");

      const suggestion = formMode ? extractFormDetails(message) : null;
      if (suggestion && Object.values(suggestion).some(Boolean)) {
        answer.textContent = "I picked out these details from your message. Anything you didn’t provide will be left unchanged. Review the form before submitting.";
        addApplyButton(suggestion, actions);
        button.disabled = false;
        button.textContent = "Ask";
        return;
      }

      try {
        const response = await assistantApi.request("/api/assistant/chat", {
          method: "POST",
          body: JSON.stringify({ message, mode: formMode ? "REQUEST_FORM" : "INFORMATIONAL" }),
        });
        answer.textContent = response.answer;
      } catch (error) {
        answer.textContent = error.message;
      } finally {
        button.disabled = false;
        button.textContent = "Ask";
      }
    });
  });

  function extractFormDetails(message) {
    const details = {};
    const componentRules = [
      ["WHOLE_BLOOD", /\bwhole\s+blood\b/i],
      ["RED_CELLS", /\b(?:red\s+cells?|packed\s+red\s+cells?)\b/i],
      ["PLASMA", /\bplasma\b/i],
      ["PLATELETS", /\bplatelets?\b/i],
      ["CRYOPRECIPITATE", /\bcryo(?:precipitate)?\b/i],
    ];
    const component = componentRules.find(([, pattern]) => pattern.test(message));
    if (component) details.component = component[0];

    const group = message.match(/(?:^|[^a-z])(ab|a|b|o)\s*(\+|−|-|positive|negative)(?=$|[^a-z])/i);
    if (group) {
      const type = group[1].toUpperCase();
      const positive = group[2] === "+" || group[2] === "−" ? group[2] === "+" : group[2].toLowerCase() === "positive";
      details.bloodGroup = `${type}_${positive ? "POSITIVE" : "NEGATIVE"}`;
    }

    const units = message.match(/\b(\d{1,2})\s*(?:units?|bags?)\b/i);
    if (units && Number(units[1]) >= 1 && Number(units[1]) <= 20) details.unitsRequested = Number(units[1]);

    const hospitalSegment = message.split(/[\n,;]+/).find((segment) => /\bhospital\b/i.test(segment));
    if (hospitalSegment) {
      const hospitalName = hospitalSegment
        .replace(/^\s*(?:(?:hospital\s+name|hospital)\s*(?:is|:)?\s*)/i, "")
        .replace(/\b(?:help me|please help|can you|fill (?:the )?form|assist me|show me)\b[\s\S]*$/i, "")
        .replace(/[\s,;:.\\-]+$/g, "")
        .trim();
      if (hospitalName.length > 0 && hospitalName.length <= 160) details.hospitalName = hospitalName;
    }

    return details;
  }

  function addApplyButton(suggestion, actions) {
    const applyButton = document.createElement("button");
    applyButton.type = "button";
    applyButton.className = "button button-outline";
    applyButton.textContent = document.querySelector("#request-form")
      ? "Use these values in the form"
      : "Open request form with these values";
    applyButton.addEventListener("click", () => {
      const requestForm = document.querySelector("#request-form");
      if (requestForm) {
        applySuggestion(requestForm, suggestion);
        actions.previousElementSibling.textContent += " Values added. Attach the hospital document and submit when ready.";
      } else {
        sessionStorage.setItem("saksham.request.formSuggestion", JSON.stringify(suggestion));
        window.location.href = assistantApi.pageUrl("request.html");
      }
    });
    actions.append(applyButton);
    actions.classList.remove("hidden");
  }

  function applySuggestion(form, suggestion) {
    for (const [name, value] of Object.entries(suggestion)) {
      const input = form.elements[name];
      if (!input) continue;
      if (input instanceof HTMLSelectElement && !Array.from(input.options).some((option) => option.value === value)) continue;
      input.value = String(value);
      input.dispatchEvent(new Event("input", { bubbles: true }));
      input.dispatchEvent(new Event("change", { bubbles: true }));
    }
  }
})();
