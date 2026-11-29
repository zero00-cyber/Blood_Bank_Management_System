# Saksham Blood Bank frontend

This is a separate HTML, CSS, and JavaScript frontend folder. Spring Boot in `../backend` can serve these files and the REST API together on port 8080. During development, VS Code Live Server can also serve the page at `http://127.0.0.1:5500/frontend/`; its API requests still go to Spring Boot on port 8080.

## Run locally

1. Start MySQL.
2. Start Spring Boot from the `backend` folder.
3. Open `http://localhost:8080` in your browser.

The backend serves this folder through `spring.web.resources.static-locations`. The configured locations support running Spring Boot from either the `backend` folder or the project root. For Live Server, the backend allows `http://127.0.0.1:5500` and `http://localhost:5500` through CORS. The browser stores the bearer token in session storage for the current tab session.

## File layout

- `index.html`: public availability lookup, registration, and sign-in.
- `user.html`: blood requests, document upload, donor profile, and assistant.
- `admin.html`: inventory and request status management.
- `css/app.css`: shared, formatted styles and responsive layout.
- `js/api.js`: shared API calls, session handling, and UI helpers.
- `js/index.js`, `js/user.js`, `js/admin.js`: page-specific behavior.
