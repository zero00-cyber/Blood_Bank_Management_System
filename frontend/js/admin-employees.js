const employeeApi = window.SakshamApi;

async function loadEmployees() {
  const target = document.querySelector("#employee-list");
  try {
    const employees = await employeeApi.request("/api/admin/employees");
    employeeApi.renderRows(target, employees, (employee) => `<article class="data-row"><strong>${employeeApi.escapeHtml(employee.email)}</strong><br><span class="muted">${employee.primaryAdmin ? "Primary administrator" : "Employee administrator"}</span>${employee.primaryAdmin ? "" : `<div class="row-actions"><button class="button button-quiet disable-employee" type="button" data-id="${employee.id}" data-email="${employeeApi.escapeHtml(employee.email)}">Remove access</button></div>`}</article>`, "No administrator accounts found.");
    target.querySelectorAll(".disable-employee").forEach((button) => button.addEventListener("click", () => {
      const dialog = document.querySelector("#employee-remove-dialog");
      document.querySelector("#employee-remove-name").textContent = `Remove admin access for ${button.dataset.email}? Their current access token will stop working.`;
      const form = document.querySelector("#employee-remove-form");
      form.dataset.employeeId = button.dataset.id;
      form.elements.primaryAdminPassword.value = "";
      dialog.showModal();
      form.elements.primaryAdminPassword.focus();
    }));
  } catch (error) { target.textContent = error.message; }
}

if (!employeeApi.requireRole("ADMIN")) {
  // The role guard redirects non-admin accounts to the public home.
} else if (!employeeApi.isAdminManager()) {
  window.location.replace(employeeApi.pageUrl("admin.html"));
} else {
  document.querySelector("#employee-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const button = form.querySelector("button[type='submit']");
    button.disabled = true;
    try {
      const values = employeeApi.formObject(form);
      await employeeApi.request("/api/admin/employees", { method: "POST", body: JSON.stringify(values) });
      form.reset();
      employeeApi.showNotice("Employee administrator account created.");
      await loadEmployees();
    } catch (error) { employeeApi.showNotice(error.message, "error"); }
    finally { button.disabled = false; }
  });
  document.querySelector("#refresh-employees").addEventListener("click", loadEmployees);
  document.querySelector("#cancel-employee-remove").addEventListener("click", () => document.querySelector("#employee-remove-dialog").close());
  document.querySelector("#employee-remove-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const button = form.querySelector("button[type='submit']");
    button.disabled = true;
    try {
      await employeeApi.request(`/api/admin/employees/${form.dataset.employeeId}/disable`, {
        method: "POST",
        body: JSON.stringify(employeeApi.formObject(form)),
      });
      document.querySelector("#employee-remove-dialog").close();
      employeeApi.showNotice("Employee access has been removed. Their existing login token is now invalid.");
      await loadEmployees();
    } catch (error) { employeeApi.showNotice(error.message, "error"); }
    finally { button.disabled = false; }
  });
  loadEmployees();
}
