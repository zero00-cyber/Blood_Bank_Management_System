# Saksham Blood Bank System — backend

## Architecture proposal

Start with one Spring Boot REST application, organized by feature (`auth`, `users`, `donors`, `inventory`, `requests`, `documents`, `admin`, `assistant`). Keep controllers thin and put business rules in services. MySQL stores account/profile, inventory, request, and document metadata. Uploaded files should go to private file/object storage; MySQL stores their metadata and storage key. AI should receive only the minimum form text needed to guide a user, never decide eligibility or approval, and never review/approve documents.

### Initial data model

- `accounts`: email, password hash, account role (`USER` or `ADMIN`), enabled state.
- `user_profiles`: account link, name, phone, and user type (`PATIENT`, `DONOR`, or `BOTH`).
- `donor_profiles`: user link, blood group, availability, last donation date; contact details remain private to authorized staff.
- `inventory_units`: blood group, units available, updated timestamp.
- `blood_requests`: requester, blood group, unit count, hospital details, status, timestamps.
- `request_documents`: request link, private storage key, original filename, content type, review status, reviewer and review time.
- `donor_outreach`: request/donor link and staff-recorded contact, screening, and donation outcomes.
- `alternative_blood_banks`: sample institution, location, and contact details for the no-stock path.

Keep user and administrator access as two login experiences backed by role-based authorization. A patient and donor share the `USER` account/login; profile capabilities depend on `userType`. Admin accounts have `ADMIN` authority and are created by an administrator or seed process, never public self-registration.

## Proposed phases

1. Project setup, configuration, health endpoint (this phase).
2. Database entities, repositories, validation, and error responses.
3. User/admin authentication and role-based authorization.
4. Donor profiles, inventory, availability lookup, and sample alternatives.
5. Blood requests, private document upload/review, admin status workflow, and outreach tracking.
6. API documentation and Postman collection, then frontend integration.
7. Informational/form-assist AI with strict scope limits.
8. Deployment of API, MySQL, frontend, and private file storage with secrets in environment settings.

## Dependencies

- Spring Web: REST controllers and JSON APIs.
- Spring Data JPA + MySQL Connector/J: relational persistence.
- Spring Validation: request validation.
- Spring Security: secure user/admin access.
- Spring Boot Test + Spring Security Test: backend tests.

The selected HTML/CSS/JavaScript frontend, Java, Spring Boot, MySQL, Maven, Git, and Postman are suitable. IntelliJ IDEA Community or VS Code with Java extensions both work. Add Flyway for versioned database changes before deployment, and private object storage for uploaded documents. Avoid selecting an LLM vendor until the core workflow and hosting constraints are known.

## Implemented in the backend so far

- `Account` stores login identity, a password hash field, and the `USER`/`ADMIN` role.
- `UserProfile` stores the shared patient/donor profile and `PATIENT`/`DONOR`/`BOTH` user type.
- `DonorProfile` stores blood group, availability, and last donation date. Contact information remains in the private user profile.
- `InventoryItem` stores the available unit count for each blood group.
- `BloodRequest` stores the requester, requested blood group and units, hospital details, and review status.
- Repository interfaces provide database lookup methods for those records.
- Shared user registration creates either a patient profile, donor profile, or both. The API never accepts a role from public registration.
- User and administrator login issue signed bearer tokens. Protected routes require the matching `USER` or `ADMIN` role.
- BCrypt stores password hashes; the JWT signing key is randomly generated and kept in the local AppData secrets file.
- Donors can create or update only their own donor profile and availability.
- Public availability checks report stock/donor availability without revealing donor contacts or exact inventory counts.
- Administrator routes return inventory counts and donor contact details; Spring Security restricts them to `ADMIN` tokens.

Hibernate is configured with `ddl-auto=update` for local development, so the tables are created when the backend starts. Before deployment, replace this with Flyway migrations.

## Configure and run

Requirements: JDK 17+ and Maven 3.6.3+. Create a local MySQL database. On this computer, Spring loads database settings from `%USERPROFILE%\AppData\Local\SakshamBloodBank\local-secrets.properties`. That file is outside the project and is not included in Git or OneDrive sync. Keep real credentials out of `application.properties`.

Alternatively, set environment variables before running:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/saksham_blood_bank?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:DB_USERNAME = 'your_local_mysql_user'
$env:DB_PASSWORD = 'your_local_mysql_password'
mvn spring-boot:run
```

The health check is `GET http://localhost:8080/api/health`. For local convenience, the default datasource assumes MySQL on `localhost:3306` and database `saksham_blood_bank`. Health, public camp/impact data, availability, assistant, registration, and unified login are public; other routes require a valid bearer token and the matching role.

## Browser frontend (local MVP)

The frontend source is in the separate `../frontend` folder. Spring Boot can serve those files on the same port as the API at `http://localhost:8080`. Alternatively, VS Code Live Server can serve the frontend from `http://127.0.0.1:5500/frontend/`; the API still runs on port 8080, and local CORS origins are configured in `app.frontend.origins`. The page includes public availability lookup, user registration/login, requests and document upload, donor profile, the informational assistant, and basic admin inventory/request status controls. The admin screen requires an administrator account created through the initial-admin setup above. The frontend keeps the access token only for the current browser tab session.

## Authentication API

- `POST /api/auth/user/register`: create a patient/donor user account. JSON fields: `email`, `password` (8–72 characters), `fullName`, `phone`, `userType` (`PATIENT`, `DONOR`, `BOTH`), and `bloodGroup` when the type includes `DONOR`.
- `POST /api/auth/login`: sign in through the single login form. The role saved for the email determines whether it opens the member or staff workspace.
- Public registration creates user accounts only. The primary administrator can add employee administrator accounts after re-entering their password.
- `GET /api/admin/employees` and `POST /api/admin/employees`: primary-administrator-only staff account management. Employee creation requires the primary administrator password again.
- `GET /api/admin/camps` and `POST /api/admin/camps`: list and publish camp name, address, date, and time. The API drafts the public announcement text.
- `GET /api/public/camps` and `GET /api/public/impact`: upcoming camp announcements and homepage totals. Donation milestones are demo data; units provided are summed from fulfilled blood requests.
- `GET /api/user/session` and `GET /api/admin/session`: protected checks for the corresponding role. Send `Authorization: Bearer <accessToken>` from the login response.

Example patient registration body:

```json
{
  "email": "patient@example.com",
  "password": "ChooseAUniquePass123!",
  "fullName": "Sample Patient",
  "phone": "+91 90000 00000",
  "userType": "PATIENT"
}
```

For `DONOR` or `BOTH`, also include a `bloodGroup`, for example `"O_POSITIVE"`.

To create the first administrator, add `app.admin.initial-email` and `app.admin.initial-password` (at least 12 characters) to the local AppData secrets file, then restart once. The app creates that account with a BCrypt password hash. After it has been created, remove the initial password line from the secrets file; the admin account remains in MySQL.

For a local classroom demo, the `local` profile seeds this primary administrator account if no configured administrator is present:

- Email: `hr@saksham.ac.in`
- Password: `SakshamDemoAdmin2026!`

Configured credentials in the local AppData secrets file take precedence. Administrator and employee addresses must use `@saksham.ac.in`; removed accounts are disabled and their bearer tokens are rejected.

## Donor and inventory API

- `PUT /api/user/donor-profile`: create or update your own donor profile using `bloodGroup`, `availability`, and optional `lastDonationDate` (`YYYY-MM-DD`). If a patient account creates a donor profile, its user type becomes `BOTH`.
- `GET /api/user/donor-profile`: read your own donor profile.
- `GET /api/availability/{bloodGroup}?units=1`: public check. It returns whether stock covers the request, whether potential donors exist, or sample alternative bank suggestions. It never returns donor names, email, or phone.
- `GET /api/admin/inventory`: admin-only inventory listing with unit counts.
- `PUT /api/admin/inventory/{bloodGroup}`: admin-only stock update; JSON body is `{ "unitsAvailable": 4 }`.
- `POST /api/admin/inventory/component/{component}/{bloodGroup}/receive`: add newly received units to the existing stock; JSON body is `{ "unitsAdded": 4 }`.
- `GET /api/admin/donors?bloodGroup=O_POSITIVE`: admin-only donor contact list for staff follow-up. It reports stored availability but does not determine eligibility or select a donor.

The alternative bank names are clearly marked demo data and must be replaced with verified local information before use.

## Blood request, document, and donor follow-up API

All routes below require a bearer token. User routes require a `USER` token; admin routes require an `ADMIN` token.

- `POST /api/user/requests`: create a request. Multipart form data requires a JSON `request` part with `component`, `bloodGroup`, `unitsRequested` (1–20), and `hospitalName`, plus an authorization `file` part. A request is accepted when matching inventory has units or a potential donor is available; otherwise it returns HTTP 409. Returns HTTP 201 and the new request ID/status.
- `GET /api/user/requests`: list only the signed-in user's requests.
- `POST /api/user/requests/{requestId}/documents`: multipart form-data, key `file`. PDF, PNG, and JPEG are accepted, up to 10 MB. Files are stored outside the project under `%USERPROFILE%\AppData\Local\SakshamBloodBank\request-documents` by default. Set `REQUEST_DOCUMENTS_DIRECTORY` to change that private local location.
- `GET /api/user/requests/{requestId}/documents`: list metadata for the signed-in user's request documents.
- `GET /api/user/requests/{requestId}/documents/{documentId}/file`: download the signed-in user's own uploaded file.
- `GET /api/admin/requests`: list requests with requester contact details for authorized staff.
- `PATCH /api/admin/requests/{requestId}/status`: body `{ "status": "UNDER_REVIEW" }`. Allowed progression: `SUBMITTED` → `UNDER_REVIEW` → `APPROVED` → `FULFILLED`; an admin can reject a submitted or under-review request. Rejected and fulfilled requests are terminal.
- `GET /api/admin/requests/{requestId}/documents`: list document metadata for review.
- `GET /api/admin/requests/documents/{documentId}/file`: download a private document for authorized review.
- `PATCH /api/admin/requests/documents/{documentId}/review`: body `{ "status": "ACCEPTED" }` or `{ "status": "REJECTED" }`. This is an administrator decision; AI does not review or approve documents.
- `POST /api/admin/requests/{requestId}/donor-outreach`: record an admin's follow-up with a donor. Body: `donorProfileId`, `contacted`, `screened`, `donationCompleted`, and optional `notes`. The server rejects a completed-donation record unless contacted and screened are both true, and the donor blood group matches the request.
- `GET /api/admin/requests/{requestId}/donor-outreach`: review follow-up history.
- `GET /api/admin/requests/{requestId}/donor-outreach/pledges`: list donors who accepted and still have an active one-unit commitment.
- `GET /api/admin/notifications/email-status`: check whether SMTP notifications are configured; this reports readiness only and never exposes credential values.
- `POST /api/user/assistant/chat`: authenticated informational/form-help assistant. JSON: `{ "message": "What does hospital address mean?", "mode": "REQUEST_FORM" }`. `mode` can be `INFORMATIONAL` or `REQUEST_FORM`; messages are limited to 1,500 characters. The assistant never sees uploaded files or other account data.

For whole-blood requests, each active donor acceptance reserves one unit against the currently needed units. A request disappears from other donors' matching lists when the remaining need reaches zero. Staff can mark an accepted donor's follow-up as completed (adds one inventory unit) or unable to donate (releases that commitment and reopens just the remaining unit count). Request responses include current inventory, donor commitments, and remaining donor need. The admin request queue defaults to active requests; rejected and fulfilled requests remain available in the all-statuses history filter.
- `POST /api/user/assistant/request-letter`: authenticated multipart form with `file` and `consent=true`. For an explicitly consented sample letter, Gemini returns only component, blood group, units, and hospital name; this endpoint does not save the file or submit a request. The same file stays in the form to attach to the request after the user reviews and manually submits it.

The assistant calls Google's Gemini Interactions API. The default model is `gemini-3.5-flash-lite` (override with `app.ai.model` or `GEMINI_MODEL`). Create a Gemini API key in [Google AI Studio](https://aistudio.google.com/app/apikey), then add these lines to `%USERPROFILE%\AppData\Local\SakshamBloodBank\local-secrets.properties` and restart Spring Boot:

```properties
app.ai.api-key=your_gemini_api_key
app.ai.model=gemini-3.5-flash-lite
```

The AI endpoints return HTTP 503 until a key is configured. Chat text and a letter selected for extraction are sent to Google Gemini with response storage disabled. Use only sample letters without real patient information: Google says free-tier content may be used to improve its services. Do not use this demo feature with real patient documents. See Google's [pricing and free-tier limits](https://ai.google.dev/gemini-api/docs/pricing), [data-use terms](https://ai.google.dev/gemini-api/terms), [Interactions API reference](https://ai.google.dev/api/interactions-api), and [document processing guide](https://ai.google.dev/gemini-api/docs/document-processing).

Postman file upload steps: choose **Body → form-data**, add a key named `file`, change its type from Text to File, and select a PDF/JPEG/PNG. Add `Authorization: Bearer <accessToken>` (or use Postman's Bearer Token authorization tab). Request and document content are private to their owner and admins; the storage folder must be backed up and moved to private object storage before public deployment.

## Email notifications

When SMTP is enabled, a submitted request sends a confirmation to the requester and an alert to enabled admin accounts. Requesters also receive an email when staff change a request status, sufficient donors commit, a donation is confirmed, or an unsuccessful pledge reopens the remaining donor need. Emails are sent after the database transaction commits; mail delivery failures are logged and do not undo a saved request or status change. User request and donor-match pages refresh progress every 15 seconds while open.

Email is disabled by default. To enable it, add SMTP settings to `%USERPROFILE%\AppData\Local\SakshamBloodBank\local-secrets.properties`, then restart Spring Boot:

```properties
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-sender@gmail.com
SMTP_PASSWORD=your-google-app-password
EMAIL_FROM=your-sender@gmail.com
EMAIL_NOTIFICATIONS_ENABLED=true
```

For Gmail, use a Google App Password rather than your normal account password. Keep this local secrets file private. For a different provider, set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, and `SMTP_PASSWORD` to that provider's SMTP settings. Until valid SMTP credentials are supplied and `EMAIL_NOTIFICATIONS_ENABLED=true`, requests continue working without sending email.

## Local verification

Run `mvn test` from this backend folder. Start MySQL first, then start the Spring Boot app with `mvn spring-boot:run`. In Postman, log in through `/api/auth/login`, then copy `accessToken` from the JSON response into the Bearer Token field for protected routes. The `USER` role cannot access any `/api/admin/**` route.

## Remaining integrations before a public release

- Add a Gemini API key to the local secrets file to enable the implemented AI assistant. The live Gemini call must be checked after configuration. The assistant must remain informational and must not make medical decisions or approve documents.
- Replace local disk document storage with a private managed object store and add malware scanning/retention policy.
- Configure production MySQL hosting, migrations, HTTPS, backups, monitoring, and deploy the API/frontend. Local `ddl-auto=update` is for development only.
- Choose and configure an email/SMS provider if donor outreach should send messages automatically. The current API lets staff record that contact, screening, and donation follow-up occurred; it does not send email or SMS.
