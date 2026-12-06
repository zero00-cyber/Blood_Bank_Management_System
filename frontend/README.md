# Saksham Blood Bank frontend

This is a separate HTML, CSS, and JavaScript frontend folder. Spring Boot in `../backend` can serve these files and the REST API together on port 8080. During development, VS Code Live Server can also serve the page at `http://127.0.0.1:5500/frontend/`; its API requests still go to Spring Boot on port 8080.

## Run locally

1. Start MySQL.
2. Start Spring Boot from the `backend` folder.
3. Open `http://localhost:8080` in your browser.

The backend serves this folder through `spring.web.resources.static-locations`. The configured locations support running Spring Boot from either the `backend` folder or the project root. For Live Server, the backend allows `http://127.0.0.1:5500` and `http://localhost:5500` through CORS. The browser stores the bearer token in session storage for the current tab session.

## File layout

- `index.html`: public awareness home, live blood-bank impact totals, public camp announcements, demo 25th/50th donation milestones, sign-in/sign-up links, and a floating assistant launcher.
- `user.html`: account and donor dashboard with the personalized floating assistant.
- `user-home.html`: signed-in community home with personalized assistant access.
- `request.html`: side-by-side component availability check and blood request form with required authorization upload, and request-form assistant chat. Requests can be submitted when matching inventory has units or a potential donor is available.
- `admin.html`: administrator overview, shortcuts, and manager-only employee link.
- `admin-requests.html`: searchable request queue, status workflow, private document download/review, and donor follow-up records.
- `admin-inventory.html`: component tabs for stock levels by blood group, with a receive-stock dialog that adds new units to the current count.
- `admin-donors.html`: donor directory filtered by blood group.
- `admin-camps.html`: create upcoming camp posts with an automatically drafted public announcement.
- `admin-employees.html`: primary-admin-only employee account management with password re-authentication.
- `login.html` and `signup.html`: one role-aware login form; public sign-up creates user accounts only.
- `js/community.js`: public camp notices, sample 25th/50th donation milestones, and live community impact totals.
- `css/app.css`: shared, formatted styles and responsive layout.
- `js/api.js`: shared API calls, authenticated document downloads, session handling, and UI helpers.
- `js/index.js`, `js/user.js`, `js/admin.js`: page-specific behavior.
