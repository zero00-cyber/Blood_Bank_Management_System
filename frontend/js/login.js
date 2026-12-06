const api = window.SakshamApi;
document.querySelector("#login-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = api.formObject(event.currentTarget);
  try {
    const result = await api.request("/api/auth/login", { method: "POST", body: JSON.stringify({ email: values.email, password: values.password }) });
    api.saveSession(result);
    window.location.assign(api.pageUrl(result.accountType === "ADMIN" ? "admin.html" : "user-home.html"));
  } catch (error) { api.showNotice(error.message, "error"); }
});
