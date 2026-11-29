const api = window.SakshamApi;
document.querySelector("#login-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = api.formObject(event.currentTarget);
  const role = values.accountType;
  const route = role === "ADMIN" ? "/api/auth/admin/login" : "/api/auth/user/login";
  try {
    const result = await api.request(route, { method: "POST", body: JSON.stringify({ email: values.email, password: values.password }) });
    api.saveSession(result, role);
    window.location.assign(api.pageUrl(role === "ADMIN" ? "admin.html" : "user-home.html"));
  } catch (error) { api.showNotice(error.message, "error"); }
});
