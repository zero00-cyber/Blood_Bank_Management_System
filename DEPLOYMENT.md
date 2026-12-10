# Saksham deployment (Render + TiDB)

The root `render.yaml` deploys the Spring Boot API and the static frontend together as one Render web service. The backend serves `frontend/` and the browser calls `/api` on that same host. The local Live Server URL on port 5500 continues to call Spring Boot on port 8080.

## Create the Render service

1. Push this project to the connected GitHub repository.
2. In Render, choose **New → Blueprint**, connect `zero00-cyber/Blood_Bank_Management_System`, and select the `main` branch.
3. Render reads `render.yaml`. Before the first deploy, provide the requested database and initial-admin values in Render’s environment setup. Do not put them in GitHub or this file.
4. In TiDB Cloud, copy the JDBC connection details from **Connect**. Use a URL in this form for `DB_URL`:

   `jdbc:mysql://<tidb-host>:4000/<database-name>?sslMode=VERIFY_IDENTITY&serverTimezone=UTC`

   Enter the TiDB database username and password in `DB_USERNAME` and `DB_PASSWORD`. Keep TLS verification enabled. Allow the Render service’s outbound IP addresses in the TiDB network access list.

5. Set `APP_ADMIN_INITIAL_EMAIL` to the HR/admin address ending in `@saksham.ac.in`, and set a unique password of at least 12 characters in `APP_ADMIN_INITIAL_PASSWORD`.
6. Once the service is healthy, open its `/api/health` endpoint. Remove `APP_ADMIN_INITIAL_PASSWORD` from Render after the admin account is created; the account remains in TiDB.

## After first deploy

- Add `GEMINI_API_KEY` in Render’s Environment settings to enable the assistant.
- To enable email, add `SMTP_USERNAME` and `SMTP_PASSWORD`, set `EMAIL_NOTIFICATIONS_ENABLED=true`, and set `EMAIL_FROM` if it differs from the SMTP username.
- The `production` profile prevents the local demo account/data initializer from running against TiDB.
- Render’s free web service has an ephemeral filesystem. Request authorization files are currently saved on local disk, so use synthetic documents for a demo and move uploads to durable private storage before relying on this deployment for real requests.
