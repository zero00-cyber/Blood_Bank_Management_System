const CACHE_NAME = "saksham-shell-v20";
const APP_FILES = [
  "./",
  "./index.html",
  "./login.html",
  "./signup.html",
  "./availability.html",
  "./user-home.html",
  "./user.html",
  "./donor-status.html",
  "./request.html",
  "./admin.html",
  "./admin-requests.html",
  "./admin-inventory.html",
  "./admin-donors.html",
  "./admin-camps.html",
  "./admin-employees.html",
  "./css/app.css",
  "./js/api.js",
  "./js/index.js",
  "./js/login.js",
  "./js/signup.js",
  "./js/availability.js",
  "./js/user-home.js",
  "./js/donor-status.js",
  "./js/user.js",
  "./js/request.js",
  "./js/admin.js",
  "./js/community.js",
  "./js/admin-camps.js",
  "./js/admin-employees.js",
  "./js/assistant.js",
  "./manifest.webmanifest",
  "./icons/saksham.svg",
];

self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_FILES)));
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(caches.keys().then((keys) => Promise.all(keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key)))));
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  if (event.request.method !== "GET" || new URL(event.request.url).origin !== self.location.origin) return;
  event.respondWith(fetch(event.request).then((response) => {
    const copy = response.clone();
    caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
    return response;
  }).catch(() => caches.match(event.request).then((cached) => cached || caches.match("./index.html"))));
});
