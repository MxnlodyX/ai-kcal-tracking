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

### Bruno API collection

Open the [bruno folder](bruno/README.md) as a collection and select **Local**. Start with **Public → Health**. The [session setup guide](bruno/README.md#connect-a-local-session) explains how to use your signed-in browser session. The update and logout requests fetch a CSRF token automatically and are disabled by default.

### Browser integration

- Navigate to `/oauth2/authorization/google` to start sign-in directly.
- Call `GET /api/me` with the session cookie for `sub`, `email`, `name`, and `picture`. Signed-out requests receive HTTP 401.
- The built-in logout page submits a CSRF-protected `POST /logout`.

### Read and update personal information

Call `GET /api/me/information` with the signed-in session to retrieve the six profile fields and the saved `kcalPerDay`, `proteinPerDay`, `carbPerDay`, and `fatPerDay`. New accounts have null values until their first update. Both GET and PUT return the same ten fields.

Send `PUT /api/me/information` with the authenticated session cookie, a valid CSRF token in `X-CSRF-TOKEN`, and `Content-Type: application/json`. The server identifies the account from the Google session. Supply all six fields.

```json
{
  "dateOfBirth": "1996-07-01",
  "sex": "MALE",
  "weight": 70,
  "height": 175,
  "activityLevel": "MODERATELY_ACTIVE",
  "dietMode": "MAINTAIN"
}
```

Weight and height accept up to three integer digits and two decimal places. A successful update returns HTTP 200 with the profile and targets and replaces the stored daily calorie and macro targets with newly calculated values rounded to whole units. The service saves all changes together. Invalid input or a rejected calculation returns 400. A missing local account returns 404.

### User tracking fields

All tracking fields are optional during sign-in. Google profile updates preserve them. The session profile endpoints return only the Google profile fields.

| Column | Meaning |
| --- | --- |
| `date_of_birth` | Past date used to derive age when needed |
| `sex` | Optional input for a sex-specific energy equation (`MALE` or `FEMALE`) |
| `weight`, `height` | Current weight in kg and height in cm |
| `activity_level` | `SEDENTARY`, `LIGHTLY_ACTIVE`, `MODERATELY_ACTIVE`, `VERY_ACTIVE`, or `EXTRA_ACTIVE` |
| `diet_mode` | Weight goal of `LOSE_WEIGHT`, `MAINTAIN`, or `GAIN_WEIGHT` |
| `kcal_per_day` | Daily calorie target in kcal |
| `protein_per_day`, `carb_per_day`, `fat_per_day` | Daily targets in whole grams |

### Nutrition calculator

`UserInformationCalculator` accepts a `UserInformationRequest` with weight in kilograms and height in centimeters. A one-argument constructor uses the system clock and default settings. Pass a `Clock` for date-specific calculations and a `NutritionSettings` object to customize the adjustments and macro percentages.

- `calculateBMI()` converts height to meters. `calculateBMR()` uses centimeters for the [Mifflin–St Jeor resting energy estimate](https://pubmed.ncbi.nlm.nih.gov/2305711/).
- `calculateTDEE()` multiplies estimated resting energy by the activity factor. `calculateCalorieGoal()` applies the selected diet mode. The default adjustment is −500, 0, or +500 kcal/day for loss, maintenance, or gain.
- `calculateMacros()` returns protein, carbs, and fat in grams per day. The default energy split is 30%, 40%, and 30%. Fractional grams are preserved.

The calculator rejects energy estimates for people under 18 and calorie goals below 1,000 kcal/day. This follows the [NIH Body Weight Planner](https://www.niddk.nih.gov/bwp) lower limit. Passing this check does not establish that a goal is appropriate for an individual. The calculator is intended for adults outside pregnancy and breastfeeding. The current request has no fields to check those conditions.

The calculator runs independently of sign-in. The user service persists its results when the profile is updated. Run its tests from `backend` with `.\mvnw.cmd "-Dtest=UserInformationCalculatorTests" test` without Docker.

### Backend structure

- `config/SecurityConfig.java` configures access rules and delegates the OAuth flow to Spring Security.
- `auth/GoogleOidcUserService.java` loads the Google identity through Spring Security and delegates profile synchronization to `UserService`.
- `user/UserService.java` synchronizes Google profile claims and updates personal information and daily targets in one transaction per operation.
- `user/User.java` maps the Flyway-managed `users` table to a JPA entity.
- `user/UserRepository.java` extends `JpaRepository`. Its native PostgreSQL upsert uses `google_sub` to handle concurrent sign-ins in one statement.
- `user/UserController.java` reads the signed-in user's profile from the session for `/` and `/api/me`.
- `user/dto/UserResponse.java` defines the Google profile returned by `/` and `/api/me`.
- `user/dto/UserInformationRequest.java` validates date of birth, sex, weight (kg), height (cm), activity level, and diet mode. `UserInformationResponse.java` maps those six fields and four daily targets from a saved user.
- `auth/GoogleLoginTests.java` under `src/test/java` checks redirects, profile access, and logout.

### Tests

Run `.\mvnw.cmd test` from `backend` with Docker running. The persistence tests use a temporary PostgreSQL container and simulated Google claims. To run only the web tests without Docker or Google credentials, use `.\mvnw.cmd "-Dtest=GoogleLoginTests" test`.
