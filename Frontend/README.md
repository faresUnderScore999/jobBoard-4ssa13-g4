# AutismCare web

Angular 22, English, live services only. The home page links to three student-owned features. Guests can explore games, levels, associated events and rewards. Personal screens use the signed-in account.

## Run locally

Use Node 24 and npm. From the repository root, run the following commands.

```sh
cd Frontend
npm ci
npm start
```

Open [localhost on port 4200](http://localhost:4200). Use this exact hostname for Keycloak. The development server proxies `/backend/...` to `http://localhost:8085/...` using [proxy.json](proxy.json). The gateway and services must be running separately. The schedule reads asynchronous copies of bookings and game activity. RabbitMQ and the consumers must be running to see changes.

## Keycloak

The realm is `AutismCare` on [localhost port 8180](http://localhost:8180). Login uses a public browser client, authorization code and PKCE S256. No client secret belongs in Angular.

1. In the realm's Clients page, check for `autismcare-web`. If it is missing, import [setup/autismcare-web.json](setup/autismcare-web.json) once. It contains local URLs for login callbacks, silent sign-in, logout and browser origin.
2. Include the roles client scope. Assign the test user a client role on `gateway` from `child`, `parent`, `educator`, `specialist` or `admin`. Check that the issued access token includes `resource_access.gateway.roles`. Staff tools appear for specialist and admin.
3. Sign in from the Angular header. Credentials stay on the Keycloak page. Tokens are held in memory. On reload, a session flag allows a silent sign-in attempt. If the browser blocks it, sign in again.
4. To use another browser client or Keycloak address, change `identity` in [session.ts](src/app/core/session.ts) and match the registered URLs. Keep the gateway role mapping consistent with the backend.

## Student ownership

| Folder under `src/app` | Responsibility |
|---|---|
| [features/events](src/app/features/events) | Browse, search, recommendations, registration, cancellation, staff event editor, roster, game and course links |
| [features/games](src/app/features/games) | Catalog, activity status, levels, related events, score logging, personal session deletion, rewards, staff game editor |
| [features/schedule](src/app/features/schedule) | Calendar navigation and filtering for appointments, events and games. Exposes the agenda used by Overview |
| [features/overview](src/app/features/overview) | Home page and navigation shortcuts |
| [core](src/app/core) | HTTP requests, access tokens, errors and Keycloak session |
| [shared](src/app/shared) | Icons, sign-in prompt, loading and retry feedback |

Keep service paths, form fields, response types and screen logic inside the appropriate feature. Each route loads on demand. Use the shared API helper with paths from [big.md](big.md). The guide covers more services than this first UI. The Games page records scores for catalog entries. It does not run game engines.

Schedule uses the signed-in subject as the child ID. Choosing a date filters the selected month locally. Dots indicate days with records. Registration cancellation keeps the cancelled record in My registrations. Calendar synchronization can take a few seconds. Game history copies may remain after deleting a personal session.

## Recovery and verification

- For a connection failure, check [gateway ping](http://localhost:8085/games/ping) and refresh the affected screen. Refresh repeats reads. Verify a failed write before submitting it again.
- For 401 or 403 responses, check the active session, issuer and gateway roles. For 409 responses, check availability, existing registrations or linked games.
- For Keycloak client errors, check the realm, browser client and exact redirect address. Keep backend permissions enforced independently of UI visibility. Some catalog writes and schedule reads are open in the current gateway.
- Use test accounts and disposable data for manual exercises. Register for a future event, inspect My registrations, refresh the matching day in Schedule, then cancel. Open an active game, save a score and check My sessions.

```sh
npm test -- --watch=false
npm run build
```

Tests use Angular's HTTP testing backend. Production files are in `dist/autism-care/browser`. Production hosting needs an SPA fallback to `index.html`, a reverse proxy stripping `/backend` and matching Keycloak settings. The Angular development proxy only applies locally.
