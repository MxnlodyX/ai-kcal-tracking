# Kcal Tracker in Bruno

## Connect a local session

1. Start the backend using the [project setup](../README.md#run-locally). In Bruno, choose **Open Collection**, open the `bruno` directory containing `bruno.json`, and select **Local**.
2. Send **Public → Health**. An HTTP 200 response with `UP` confirms that the backend is reachable.
3. Open [Google sign-in](http://localhost:8080/login) in your browser. Once signed in, visit [your profile](http://localhost:8080/api/me).
4. In the browser's developer tools, open **Application → Cookies → http://localhost:8080** (Chrome or Edge). Copy only the value of the app's `JSESSIONID` cookie.
5. In Bruno, edit **Local**, paste that value into the secret `sessionId` field and save. Leave it marked as secret. Send **Auth → Get Current User** to check the account.

The session ID grants access to your account. Keep it out of the request files, terminal history, Git and shared screenshots. Only use a session from the local app. A Google client secret or Google access token is unnecessary. Keep `baseUrl` on localhost.

## Requests

| Request | Method and path | Expected result |
| --- | --- | --- |
| Public → Health | `GET /actuator/health` | 200, status UP |
| Auth → Get Current User | `GET /api/me` | 200, Google profile |
| Auth → Get CSRF Token | `GET /api/csrf` | 200, token for the current session |
| User → Get User Information | `GET /api/me/information` | 200, saved profile and daily targets |
| User → Update User Information | `PUT /api/me/information` | 200, saved profile fields |
| Session → Logout | `POST /logout` | 302 to the login page |

Both write requests fetch a fresh CSRF token with the same session cookie before sending. The scripts pass the token through the `X-CSRF-TOKEN` header in memory. No manual CSRF copying is needed.

**Before updating**, edit the example JSON in Bruno and set `allowProfileUpdate` to `true` in **Local**. Send **Update User Information**. This replaces the six profile fields and recalculates daily calorie and macro targets. Weight is in kilograms and height is in centimeters. Use a test account for example data.

**Before logging out**, set `allowLogout` to `true`. Sending **Logout** ends the shared browser session too. Clear the secret afterward. Reset both flags to `false` before running the whole collection again. The flags and request body are stored in project files, so avoid committing personal data or enabled writes.

## Troubleshooting

- **401** means the session is missing or expired. Repeat the sign-in and replace `sessionId`. If Bruno already stores a stale `JSESSIONID` in its cookie manager for localhost, remove that duplicate.
- **403** on a write means you should check the matching opt-in flag and send **Get CSRF Token** to verify the session.
- **404** from **Get CSRF Token** after sign-in means the backend may need a restart to load the new controller.
- **400** on an update means the input or the calculated targets failed validation. See the [profile contract](../README.md#update-personal-information).

To check the running backend with the optional [Bruno CLI](https://docs.usebruno.com/bru-cli/quick-start), run `bru run Public --env Local` from this folder. The desktop secret stays in the app.
