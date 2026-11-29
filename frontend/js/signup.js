const api = window.SakshamApi;
api.fillBloodGroups();
document.querySelector("#register-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = api.formObject(event.currentTarget);
  values.userType = "BOTH";
  try {
    const result = await api.request("/api/auth/user/register", { method: "POST", body: JSON.stringify(values) });
    api.saveSession(result, "USER");
    window.location.assign(api.pageUrl("user-home.html"));
  } catch (error) { api.showNotice(error.message, "error"); }
});
