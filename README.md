# ai-kcal-tracking

## Google sign-in

The Spring Boot backend uses Google OpenID Connect and a server-side session.
Flyway creates the `users` table at startup. The first Google sign-in creates a local user.
Later sign-ins refresh the email, display name, picture URL and last login time, keeping the same local ID.
Accounts are matched by [Google's stable subject identifier](https://developers.google.com/identity/openid-connect/openid-connect) (`sub`).
The profile endpoint reads the session. Logging out ends the session and leaves the database record in place.
Google tokens are excluded from both the profile response and the user table.

### Run locally

1. Install JDK 21 or later and start Docker Desktop.
2. In [Google Auth Platform](https://console.cloud.google.com/auth/clients), configure the consent screen and create a **Web application** OAuth client. Add your account as a test user if required.
3. Add `http://localhost:8080/login/oauth2/code/google` as an authorized redirect URI. Google requires an [exact match](https://developers.google.com/identity/openid-connect/openid-connect) including the port and path.
4. If the repository root has no `.env`, copy `.env.example` to `.env`. Set the PostgreSQL password and fill in `GOOGLE_OAUTH_CLIENT_ID` and `GOOGLE_OAUTH_CLIENT_SECRET`. If another PostgreSQL instance uses port 5432, set `POSTGRES_PORT=15432` for Docker. Use unquoted values. Keep `.env` out of Git.
5. From the repository root, run the following in PowerShell. Spring Boot uses the root Compose file to start PostgreSQL.

   ```powershell
   Set-Location backend
   .\mvnw.cmd spring-boot:run
   ```

Open [the sign-in page](http://localhost:8080/login) and choose Google.
After sign-in, [the home page](http://localhost:8080/) shows your profile.
Visit [the logout page](http://localhost:8080/logout) and confirm to end the app session.

The OpenAI models are optional. To use them, activate the `openai` Spring profile and supply `SPRING_AI_OPENAI_API_KEY`.

### Browser integration

- Navigate to `/oauth2/authorization/google` to start sign-in directly.
- Call `GET /api/me` with the session cookie for `sub`, `email`, `name`, and `picture`. Signed-out requests receive HTTP 401.
- The built-in logout page submits a CSRF-protected `POST /logout`.

### Tests

Run `.\mvnw.cmd test` from `backend` with Docker running. The persistence tests use a temporary PostgreSQL container and simulated Google claims. To run only the web tests without Docker or Google credentials, use `.\mvnw.cmd "-Dtest=GoogleLoginTests" test`.
