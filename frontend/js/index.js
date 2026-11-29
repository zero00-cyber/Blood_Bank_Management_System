const api = window.SakshamApi;

if (api.getToken()) {
  const destination = api.getRole() === "ADMIN" ? "admin.html" : "user-home.html";
  window.location.replace(api.pageUrl(destination));
}
