# AutismCare frontend API guide

This guide covers 160 HTTP handlers across the application services and gateway, including diagnostics. Start with [connection and login](#connection-and-login), then use the request tables and JSON examples. All IDs and dates in examples are illustrative. Use the IDs returned by your environment.

| Screen | Start here | First request |
|---|---|---|
| Discover events | [Events](#events) | `GET /events/events` |
| My bookings | [My registrations](#my-registrations) | `GET /events/registrations/me` |
| Game library | [Games](#games) | `GET /games/games` |
| My scores | [My sessions](#my-sessions) | `GET /games/sessions/me` |
| Calendar | [Schedule](#schedule) | `GET /schedule/{childId}` |
| Courses and quizzes | [Learning](#learning) | `GET /cours/courses` |
| Booking and follow-up | [Consultations](#consultations) | `GET /consultations/specialists` |
| Pictograms and requests | [Communication](#communication) | `GET /communications/boards/child/{childId}` |
| Resource library | [Resources](#resources) | `GET /api/resources` on the standalone service |
| Connectivity | [Diagnostics](#diagnostics) | `GET /games/ping` |

## Connection and login

- Local gateway base URL is `http://localhost:8085`. Append the path exactly, including repeated segments such as `/games/games`. For a smoke test, open `http://localhost:8085/games/games`.
- For a separate frontend dev server, proxy the six prefixes `/events`, `/games`, `/schedule`, `/cours`, `/consultations` and `/communications` to the gateway. Preserve the path and Authorization header. A browser may block direct cross-origin calls even when Postman works. Keep frontend page URLs separate from proxied paths.
- Substitute each `{placeholder}` with an encoded value. Query parameters appear in the input column. Send JSON with `Content-Type: application/json` when a body is specified. Omit the body otherwise.
- `Thing[]` means a JSON array, possibly empty. For standard create and edit tables, the example is the request body. The returned object normally includes those fields plus `id`. Exceptions and additional response fields appear below each table. Use the returned object to update the UI.

### Identity and permissions

1. Configure a browser client in Keycloak for the frontend origin and redirect URI. Use an OIDC client library with authorization code and PKCE. Keep client secrets out of the frontend.
2. Set the issuer to `http://localhost:8180/realms/AutismCare`. The discovery URL is `http://localhost:8180/realms/AutismCare/.well-known/openid-configuration`. The library handles login, token exchange, renewal and logout. There is no application login controller.
3. Send `Authorization: Bearer <access_token>` on protected calls. Use `sub` for the signed-in user and `resource_access.gateway.roles` for menu visibility. Ensure the frontend client's access token includes the gateway roles. The gateway maps these values to Spring authorities such as `ROLE_parent`.
4. Clear cached personal data on logout or account change. Include the signed-in subject and selected child in cache keys where relevant.

| Access | Meaning in this guide |
|---|---|
| Open | The current gateway has no role check for this operation. This includes some writes and sensitive reads. Confirm authorization requirements before deployment. |
| Member | Any of `admin`, `specialist`, `educator`, `parent` or `child` |
| Staff | `admin` or `specialist` |
| Mine | Member with ownership determined from the verified JWT subject, including when staff use `/me` |
| Owner/staff | Member reading their own record, or staff reading any record |
| Direct | Different base URL, outside the gateway rules |
| Blocked | Depends on a missing service in this stack |

A parent's `/me` call refers to the parent. Selecting a child in the UI does not change the token subject. A path containing `{childId}` does not by itself enforce ownership. Hide inappropriate controls and handle backend denials.

### Shared TypeScript client

Use an empty base with the dev proxy, or set the gateway URL if cross-origin access is configured. Supply the token from your sign-in library after checking expiry. The helper returns `undefined` for empty responses, including successful 200 responses with no content.

```ts
const base = ""
type Options = {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE"
  token?: string
  body?: unknown
  signal?: AbortSignal
}

class ApiError extends Error {
  constructor(public status: number, public data: unknown) {
    super("HTTP " + status)
  }
}

async function api<T>(path: string, options: Options = {}): Promise<T | undefined> {
  const { method = "GET", token, body, signal } = options
  const headers = new Headers()
  if (token) headers.set("Authorization", "Bearer " + token)
  if (body !== undefined) headers.set("Content-Type", "application/json")
  const res = await fetch(base + path, {
    method, headers, signal, body: JSON.stringify(body)
  })
  const text = await res.text()
  let data: unknown = text || undefined
  if (text && res.headers.get("content-type")?.includes("json")) {
    data = JSON.parse(text)
  }
  if (!res.ok) throw new ApiError(res.status, data)
  return data as T | undefined
}

type Registration = {
  id: number
  eventId: number
  userId: string
  status: "PENDING" | "CONFIRMED" | "CANCELLED"
}

async function register(eventId: number, token: string) {
  return api<Registration>("/events/registrations/me", {
    method: "POST", token, body: { eventId }
  })
}

async function myCalendar(subject: string) {
  return api<CalendarRow[]>("/schedule/" + encodeURIComponent(subject))
}
type CalendarRow = {
  entry_type: "appointment" | "event"
  start_at: string
  status: string
}
```

### Error handling

| Result | UI action |
|---|---|
| 400 | Check JSON field names, IDs, dates, enum spelling and fields forbidden on personal writes. |
| 401 | Refresh or sign in again. Check issuer and token expiry. Omit stale tokens on open routes. |
| 403 | Check the gateway client roles. Disable the denied action. |
| 404 | Show an unavailable record. Personal detail routes can also hide another user's record. |
| 409 | Show a conflict and refresh the relevant list, for example a full event or linked game. |
| 500 / 503 | Preserve form input. Offer retry for reads. Check whether a write succeeded before repeating it. |
| Fetch failed without an HTTP status | Check the gateway, proxy, CORS and connectivity. Ignore intentional aborts. |

Error bodies vary. Look for `message`, `error` or plain text and provide a local fallback when empty. Disable submit while a write is pending.

### IDs and dates

- Event, game and course entity IDs are numbers. Registration `userId`, session `childId` and schedule lookup keys are strings. Personal writes use the Keycloak subject automatically.
- Learning endpoints require numeric child IDs and numeric course resource IDs. Resource-service uses string IDs. Keep an explicit mapping where required. A UUID cannot be converted to a learning ID with `parseInt`.
- Java local timestamps such as `2030-05-01T10:00:00` have no offset. Preserve the intended local time on form submission. Schedule responses can include UTC timestamps. Parse offsets when present and apply a consistent display timezone. Use `YYYY-MM-DD` for date-only filters.

## Events

For the browse page load event types and events, then join on `eventTypeId`. Fetch personal registrations once to mark booked cards. A capacity is a limit, not a count of available seats.

### Event types

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /events/event-types` | Member | List all | 200 EventType[] |
| `GET /events/event-types/{id}` | Member | Load one by ID | 200 EventType |
| `POST /events/event-types` | Staff | Create with the JSON below | 201 EventType |
| `PUT /events/event-types/{id}` | Staff | Edit with the JSON below | 200 EventType |
| `DELETE /events/event-types/{id}` | Staff | Delete by ID | 204 empty |
| `GET /events/event-types/{id}/events` | Member | List events of this type | 200 Event[] |

```json
{"name":"Workshop"}
```

### Event catalog

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /events/events` | Member | List all | 200 Event[] |
| `GET /events/events/{id}` | Member | Load one by ID | 200 Event |
| `POST /events/events` | Staff | Create with the JSON below | 201 Event |
| `PUT /events/events/{id}` | Staff | Edit with the JSON below | 200 Event |
| `DELETE /events/events/{id}` | Staff | Delete by ID | 204 empty |
| `GET /events/recommendations/{childId}` | Member | Use the child's string ID for available events | 200 Event[] |
| `GET /events/events/by-game/{gameId}` | Member | All linked events including past events | 200 Event[] |
| `GET /events/events/by-game/{gameId}/exists` | Member | Check for any link | 200 `{"gameId":7,"linked":true}` |
| `POST /events/events/{eventId}/games` | Staff | Replace game links with a JSON array such as `[7,8]` | 200 empty |
| `POST /events/events/{eventId}/courses` | Staff | Add one course with `{"courseId":5}` | 200 LinkedCourses |

```json
{"title":"Music workshop","startAt":"2030-05-01T10:00:00","location":"Room 2","capacity":12,"eventTypeId":3}
```

Create with an existing `eventTypeId`. PUT updates title, time, location and capacity only. An Event also returns `linkedGameIds`. Save game links separately and reload the event. Game activation happens asynchronously.

Course linking validates the course synchronously. Handle missing courses, duplicates and unavailable services. Keep the returned list for the current screen. There is no separate GET for linked courses in this controller.

```json
{"eventId":42,"eventTitle":"Music workshop","linkedCourseIds":[5,9]}
```

Recommendations exclude past, full and already booked events and those starting at exactly the same time as a schedule item. Overlapping durations with different start times are possible. Show a retry option if schedule lookup fails.

### My registrations

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /events/registrations/me` | Mine | List my registrations including cancelled rows, newest ID first | 200 Registration[] |
| `POST /events/registrations/me` | Mine | Register with `{"eventId":42}` only | 201 Registration |
| `DELETE /events/registrations/me/{id}` | Mine | Cancel by registration ID | 204 empty |
| `GET /events/registrations/{id}` | Owner/staff | Open one registration | 200 Registration |

Example response from a personal registration

```json
{"id":91,"eventId":42,"userId":"user-123","status":"PENDING"}
```

Use `91` for cancellation and `42` for the event detail page. Sending a user ID or status on personal creation can return 400. A duplicate, past or full event returns 409. Cancellation retains the row as `CANCELLED`. Refresh personal registrations and recommendations after changes. The calendar updates through RabbitMQ, including for `PENDING` bookings.

### Registration management

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /events/registrations` | Staff | List all registrations | 200 Registration[] |
| `GET /events/events/{id}/registrations` | Staff | Roster by event ID | 200 Registration[] |
| `GET /events/registrations/events/{eventId}` | Staff | Same roster via registration controller | 200 Registration[] |
| `POST /events/registrations` | Staff | Create for a user with the body below | 201 Registration |
| `PUT /events/registrations/{id}` | Staff | Update owner, status and optionally event | 200 Registration |
| `DELETE /events/registrations/{id}` | Staff | Permanently remove a registration | 204 empty |

```json
{"eventId":42,"userId":"user-123","status":"CONFIRMED"}
```

Statuses are `PENDING`, `CONFIRMED` and `CANCELLED`. Use the personal route for self-service cancellation.

## Games

### Game library

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /games/games` | Open | List all | 200 Game[] |
| `GET /games/games/{id}` | Open | Load one by ID | 200 Game |
| `POST /games/games` | Open | Create with the JSON below | 201 Game |
| `PUT /games/games/{id}` | Open | Edit with the JSON below | 200 Game |
| `DELETE /games/games/{id}` | Staff | Delete by ID | 204 empty |
| `GET /games/games/{id}/events` | Open | Find events linked to the game | 200 Event[] |
| `POST /games/games/activate` | Open | Activate several games with `[7,8]` | 200 Game[] |
| `GET /games/games/{gameId}/levels` | Open | List levels for a game | 200 Level[] |
| `GET /games/games/{gameId}/sessions` | Staff | List all plays for a game | 200 Session[] |

```json
{"title":"Match colors","category":"Memory","minLevel":1,"active":true}
```

PUT accepts partial edits. Changing `active` from true to false with `{"active":false}` queues automatic unlinking from events. Refresh linked events after processing. Deletion checks every event, including past events. Handle 409 when linked and 503 when verification fails. Confirm deletion in the UI because levels and sessions can also be removed.

### Levels

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /games/levels` | Open | List with optional `?gameId=7` | 200 Level[] |
| `GET /games/levels/{id}` | Open | Load one by ID | 200 Level |
| `POST /games/levels` | Open | Create with the JSON below | 201 Level |
| `PUT /games/levels/{id}` | Open | Edit with the JSON below | 200 Level |
| `DELETE /games/levels/{id}` | Open | Delete by ID | 204 empty |

```json
{"gameId":7,"difficulty":2}
```

### Rewards

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /games/rewards` | Open | List all | 200 Reward[] |
| `GET /games/rewards/{id}` | Open | Load one by ID | 200 Reward |
| `POST /games/rewards` | Open | Create with the JSON below | 201 Reward |
| `PUT /games/rewards/{id}` | Open | Edit with the JSON below | 200 Reward |
| `DELETE /games/rewards/{id}` | Open | Delete by ID | 204 empty |

```json
{"label":"First win","threshold":50}
```

### My sessions

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /games/sessions/me` | Mine | My history, newest first, optional `?gameId=7` | 200 Session[] |
| `POST /games/sessions/me` | Mine | Submit `{"gameId":7,"score":85}` only | 201 Session |
| `GET /games/sessions/{id}` | Owner/staff | Open one play | 200 Session |
| `DELETE /games/sessions/me/{id}` | Mine | Permanently delete my session by session ID | 204 empty |

Submit once at the end of a game. Use a nonnegative integer score. The service sets the child and time. Supplying an owner, reward, ID or timestamp can return 400. A missing game returns 404.

```json
{"id":48,"childId":"user-123","score":85,"playedAt":"2030-05-01T11:15:00","gameId":7,"rewardId":null}
```

Refresh `/games/sessions/me?gameId=7` after saving or deleting. Use this list for personal history. The schedule copy is asynchronous and can retain deleted sessions.

### Session management

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /games/sessions` | Staff | All sessions, optional `?gameId=7` | 200 Session[] |
| `POST /games/sessions` | Staff | Record a session using the body below | 201 Session |
| `PUT /games/sessions/{id}` | Staff | Edit a session using the body below | 200 Session |
| `DELETE /games/sessions/{id}` | Staff | Delete a session permanently | 204 empty |

```json
{"childId":"user-123","score":85,"playedAt":"2030-05-01T11:15:00","gameId":7,"rewardId":2}
```

## Schedule

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /schedule/{childId}` | Open | Combined calendar sorted by start time | 200 CalendarRow[] |
| `GET /schedule/events/{childId}` | Open | Visible event bookings only | 200 EventRow[] |
| `GET /schedule/games/{childId}` | Open | Recorded game activity sorted by play time | 200 GameRow[] |

Use the registration's `userId` as the schedule `childId`. For example, `GET /schedule/events/user-123` can return the following array.

```json
[
  {
    "registration_id":"91","event_id":"42","child_id":"user-123",
    "title":"Music workshop","location":"Room 2","start_at":"2030-05-01T09:00:00.000Z",
    "status":"PENDING","created_at":"2030-04-10T12:00:00.000Z"
  }
]
```

| Row | Fields and rendering |
|---|---|
| CalendarRow | Switch on `entry_type`. Shared fields are `child_id, start_at, status, created_at`. Fields for the other row type can be null. |
| `appointment` | Use `appointment_id` to open the booking. Also includes `id, parent_id, specialist, mode, end_at`. |
| `event` | Use `registration_id` for cancellation and `event_id` for details. Display `title, location`. Event rows have no end time. |
| EventRow | Fields shown in the JSON above. This separate list omits `entry_type` and hides cancelled or deleted registrations. |
| GameRow | `id, session_id, child_id, game_id, score, played_at, entry_type, created_at`. Games are separate from the combined calendar. |

Use a stable key such as `event:91` or `appointment:<appointment_id>`. The schedule has no HTTP write routes. Save through the originating service and show its response immediately. Re-fetch the schedule after a short delay with a bounded retry. A missing row is not a reason to submit another booking.

## Learning

Use the exact prefix `/cours`. IDs are numeric. For a child dashboard, load assignments and competences by child, resolve each course, then load evaluations and questions on demand. All `by-` filters below require the indicated query parameter.

### Course catalog

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /cours/courses` | Open | List all | 200 Course[] |
| `GET /cours/courses/{id}` | Open | Load one by ID | 200 Course |
| `POST /cours/courses` | Open | Create with the JSON below | 201 Course |
| `PUT /cours/courses/{id}` | Open | Edit with the JSON below | 200 Course |
| `DELETE /cours/courses/{id}` | Open | Delete by ID | 204 empty |

```json
{"title":"Colors","category":"Visual","level":"Beginner","ageMin":4,"ageMax":9,"resourceIds":[12,13]}
```

### Competences

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /cours/competences` | Open | List all | 200 Competence[] |
| `GET /cours/competences/{id}` | Open | Load one by ID | 200 Competence |
| `POST /cours/competences` | Open | Create with the JSON below | 201 Competence |
| `PUT /cours/competences/{id}` | Open | Edit with the JSON below | 200 Competence |
| `DELETE /cours/competences/{id}` | Open | Delete by ID | 204 empty |
| `GET /cours/competences/by-child` | Open | Filter with `?childId=23` | 200 Competence[] |

```json
{"childId":23,"name":"Color recognition","mastery":65}
```

### Course assignments

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /cours/course-assignments` | Open | List all | 200 Assignment[] |
| `GET /cours/course-assignments/{id}` | Open | Load one by ID | 200 Assignment |
| `POST /cours/course-assignments` | Open | Create with the JSON below | 201 Assignment |
| `PUT /cours/course-assignments/{id}` | Open | Edit with the JSON below | 200 Assignment |
| `DELETE /cours/course-assignments/{id}` | Open | Delete by ID | 204 empty |
| `GET /cours/course-assignments/by-child` | Open | Filter with `?childId=23` | 200 Assignment[] |
| `GET /cours/course-assignments/by-course` | Open | Filter with `?courseId=5` | 200 Assignment[] |

```json
{"courseId":5,"childId":23,"status":"IN_PROGRESS","progress":30}
```

### Evaluations

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /cours/evaluations` | Open | List all | 200 Evaluation[] |
| `GET /cours/evaluations/{id}` | Open | Load one by ID | 200 Evaluation |
| `POST /cours/evaluations` | Open | Create with the JSON below | 201 Evaluation |
| `PUT /cours/evaluations/{id}` | Open | Edit with the JSON below | 200 Evaluation |
| `DELETE /cours/evaluations/{id}` | Open | Delete by ID | 204 empty |
| `GET /cours/evaluations/by-course` | Open | Filter with `?courseId=5` | 200 Evaluation[] |

```json
{"courseId":5,"title":"Choose a color","level":"Beginner"}
```

### Questions

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /cours/questions` | Open | List all | 200 Question[] |
| `GET /cours/questions/{id}` | Open | Load one by ID | 200 Question |
| `POST /cours/questions` | Open | Create with the JSON below | 201 Question |
| `PUT /cours/questions/{id}` | Open | Edit with the JSON below | 200 Question |
| `DELETE /cours/questions/{id}` | Open | Delete by ID | 204 empty |
| `GET /cours/questions/by-evaluation` | Open | Filter with `?evaluationId=8` | 200 Question[] |

```json
{"evaluationId":8,"text":"Which color is the sky on a clear day?","options":["Blue","Green"],"correctAnswer":"Blue"}
```

### Evaluation results

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /cours/evaluation-results` | Open | List all | 200 Result[] |
| `GET /cours/evaluation-results/{id}` | Open | Load one by ID | 200 Result |
| `POST /cours/evaluation-results` | Open | Create with the JSON below | 201 Result |
| `PUT /cours/evaluation-results/{id}` | Open | Edit with the JSON below | 200 Result |
| `DELETE /cours/evaluation-results/{id}` | Open | Delete by ID | 204 empty |
| `GET /cours/evaluation-results/by-child` | Open | Filter with `?childId=23` | 200 Result[] |
| `GET /cours/evaluation-results/by-evaluation` | Open | Filter with `?evaluationId=8` | 200 Result[] |

```json
{"evaluationId":8,"childId":23,"score":80,"date":"2030-05-01T12:00:00","competenceId":4}
```

Keep `mastery`, `progress` and `score` between 0 and 100. Assignment status is a string. Question responses include `correctAnswer`, so hide that field in the quiz view. The result endpoint receives the score and competence ID directly. Refresh results after submitting.

## Consultations

Specialist, availability, appointment and note IDs are UUID strings. Parent, child, author and Keycloak identifiers are strings.

### Specialists and weekly availability

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /consultations/specialists` | Open | Populate specialist picker | 200 Specialist[] |
| `GET /consultations/specialists/{id}` | Open | Load specialist profile | 200 Specialist |
| `POST /consultations/specialists` | Open | Create profile with the first body below | 201 Specialist |
| `GET /consultations/specialists/{id}/availabilities` | Open | Read weekly windows for a specialist | 200 Availability[] |
| `POST /consultations/specialists/{id}/availabilities` | Open | Add a window with the second body below | 201 Availability |

Specialist profile

```json
{"keycloakUserId":"specialist-1","firstName":"Amal","lastName":"Ali","specialty":"PSYCHOLOGUE","modes":["EN_LIGNE","PRESENTIEL"]}
```

Specialties are `PSYCHOLOGUE`, `ORTHOPHONISTE`, `PSYCHOMOTRICIEN` and `EDUCATEUR_SPECIALISE`. Use a supported mode from the selected specialist.

Weekly availability uses an uppercase weekday from `MONDAY` to `SUNDAY`. Generate candidate start times from the window and slot duration. Check existing appointments before presenting a slot as free.

```json
{"dayOfWeek":"WEDNESDAY","startTime":"09:00:00","endTime":"12:00:00","slotDurationMin":30}
```

### Appointments

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /consultations/appointments` | Open | List with optional `?childId=user-123` | 200 Appointment[] |
| `GET /consultations/appointments/{id}` | Open | Load one by ID | 200 Appointment |
| `POST /consultations/appointments` | Open | Create with the JSON below | 201 Appointment |
| `PUT /consultations/appointments/{id}` | Open | Edit with the JSON below | 200 Appointment |
| `DELETE /consultations/appointments/{id}` | Open | Delete by ID | 204 empty |
| `PATCH /consultations/appointments/{id}/status` | Open | Confirm with `{"status":"CONFIRME"}` or use transitions below | 200 Appointment |
| `GET /consultations/appointments/{id}/notes` | Open | Read follow-up notes | 200 Note[] |
| `POST /consultations/appointments/{id}/notes` | Open | Add a note with the body below | 201 Note |
| `GET /consultations/appointments/{id}/preparation` | Open | Prepare a visit using learning data | 200 Preparation |

```json
{"specialistId":"2a1cfa1d-b256-4513-bad3-78c47da72d4f","parentId":"parent-1","childId":"user-123","startAt":"2030-05-01T09:00:00","endAt":"2030-05-01T09:30:00","mode":"EN_LIGNE","reason":"Initial visit"}
```

An Appointment includes `id`, a nested `specialist`, `status`, parent and child IDs, times, mode and reason. Use the status action for cancellations so that downstream consumers receive the change.

| Current status | Allowed next values |
|---|---|
| `EN_ATTENTE` | `CONFIRME` or `ANNULE` |
| `CONFIRME` | `TERMINE` or `ANNULE` |
| `TERMINE` or `ANNULE` | No further transitions |

Cancellation requires a reason, for example `{"status":"ANNULE","cancelReason":"Unavailable"}`. Confirming a past appointment or requesting an invalid transition can return 409. Confirmation and cancellation publish schedule changes.

Add a note only for `CONFIRME` or `TERMINE` appointments. A Note includes an ID and the following fields.

```json
{"authorId":"specialist-1","content":"Practice matching colors.","visibleToParent":true}
```

Preparation returns `appointmentId, childId, specialist, startAt, averageMastery, weakCompetences, strongCompetences, advice`.

### Child reports

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /consultations/children/{childId}/activity-report` | Open | Show game performance | 200 ActivityReport |
| `GET /consultations/children/{childId}/dossier` | Open | Summarize visits, learning and games | 200 Dossier |
| `GET /consultations/children/{childId}/recommendation` | Open | Suggest a specialist | 200 Recommendation |

- ActivityReport includes `childId, since, sessionsCount, distinctGames, averageScore, trend, comment`.
- Dossier includes `childId, totalAppointments, completedAppointments, cancelledAppointments, attendanceRate, nextAppointment, followUpNotes, competences, averageMastery, gameSessions, averageGameScore, globalStatus`.
- Recommendation includes `childId, recommendedSpecialty, priority, reasons, availableSpecialists`. Each specialist summary has `id, name, modes`.

Reports that fetch all game sessions may require a staff token for complete data. Handle unavailable or missing sections separately from a genuine zero score.

## Communication

Use string IDs for pictograms, boards, requests, children and notifications. Keep the order of selected pictograms when building a sentence.

### Pictograms

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /communications/pictograms` | Open | List with optional `?category=BESOIN&ids=p1&ids=p2` | 200 Pictogram[] |
| `GET /communications/pictograms/{id}` | Open | Load one by ID | 200 Pictogram |
| `POST /communications/pictograms` | Open | Create with the JSON below | 201 Pictogram |
| `PUT /communications/pictograms/{id}` | Open | Edit with the JSON below | 200 Pictogram |
| `DELETE /communications/pictograms/{id}` | Open | Delete by ID | 204 empty |
| `POST /communications/pictograms/import/{resourceId}` | Open | Import an IMAGE, optional `?category=BESOIN`, no body | 201 Pictogram |

```json
{"label":"Water","category":"BESOIN","imageUrl":"https://example.org/water.png","level":1}
```

Categories are `BESOIN`, `EMOTION`, `ACTION`, `ACTIVITE`, `LIEU`, `PERSONNE` and `URGENCE`. Responses also include `resourceId, usageCount, createdAt`. Levels range from 1 to 3. Import maps FACILE, MOYEN and DIFFICILE to those levels respectively. Handle 400 for a non-image and 409 for a duplicate.

### Boards

| Request | Access | Input and use | Success |
|---|---|---|---|
| `POST /communications/boards` | Open | Create a board using the body below | 201 BoardView |
| `GET /communications/boards/{id}` | Open | Display a board | 200 BoardView |
| `GET /communications/boards/child/{childId}` | Open | List a child's boards | 200 BoardView[] |
| `PUT /communications/boards/{id}/items` | Open | Replace the ordered selection with `{"pictogramIds":["p2","p1"]}` | 200 BoardView |
| `DELETE /communications/boards/{id}` | Open | Remove a board | 204 empty |
| `POST /communications/boards/{id}/adapt-to-mastery` | Open | Recalculate level from competences, no body | 200 Adaptation |
| `GET /communications/boards/{id}/history` | Open | List previous level changes | 200 History[] |

```json
{"childId":"23","title":"Daily needs","level":1,"pictogramIds":["p1","p2"]}
```

- BoardView contains `id, childId, title, level, maxItems, pictograms, updatedAt`. Render the returned pictograms. Levels 1, 2 and 3 allow 8, 16 and 32 items respectively.
- Adaptation returns `boardId, childId, averageMastery, weakestCompetence, previousLevel, newLevel, removedPictogramIds`. Mastery below 40 selects level 1, below 70 selects level 2, otherwise level 3. Reload the board because items can be removed. Use an ID compatible with the learning service.
- History contains `id, boardId, childId, previousLevel, newLevel, averageMastery, removedPictograms, changedAt`. The removed count is numeric.

### Requests and notifications

| Request | Access | Input and use | Success |
|---|---|---|---|
| `POST /communications/boards/{id}/requests` | Open | Send the selected pictograms with the body below | 201 ChildRequest |
| `GET /communications/requests/child/{childId}` | Open | List requests for a child | 200 ChildRequest[] |
| `GET /communications/requests/{id}` | Open | Read one request | 200 ChildRequest |
| `PATCH /communications/requests/{id}/status` | Open | Send `{"status":"ACKNOWLEDGED"}` then later `{"status":"RESOLVED"}` | 200 ChildRequest |
| `GET /communications/notifications/child/{childId}` | Open | Optional `?unreadOnly=true`, defaults to false | 200 Notification[] |
| `PATCH /communications/notifications/{id}/read` | Open | Mark as read, no body | 200 Notification |

```json
{"childId":"23","pictogramIds":["p1"]}
```

Use the board's child and at least one pictogram. ChildRequest includes `id, boardId, childId, pictogramIds, sentence, priority, status, sentAt, acknowledgedAt, resolvedAt`. Highlight `URGENT` separately from `NORMAL`. Advance one step at a time from `SENT` to `ACKNOWLEDGED` to `RESOLVED`.

Notification includes `id, childId, type, message, referenceId, read, createdAt`. Refresh the unread count after marking one as read.

### Reports and visual schedule

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /communications/children/{childId}/report` | Open | Load combined communication, visit and game statistics | 200 ChildReport |
| `GET /communications/children/{childId}/schedule` | Open | Optional `?date=2030-05-01`, defaults to server today | 200 DailySchedule |

ChildReport has `childId, generatedAt, communication, consultations, games, alerts, unavailableSources`. Use `communication.totalRequests`, `urgentRequests`, `pendingRequests`, `averageAcknowledgeMinutes` and `mostUsedPictograms` for request charts. Consultations include total, next and last appointments. Games include `sessionsLast30Days, averageScore, trend`. Use `unavailableSources` to label incomplete sections.

DailySchedule has `childId, date, items`. Each item includes `start, end, type, title, place, pictogram`. Types are `RENDEZ_VOUS` and `EVENEMENT`. This view combines live sources and may require staff access to event rosters. Use the schedule service for the registration-backed calendar.

## Resources

**Standalone base URL** is `http://localhost:8086` when running resource-service locally with its default port. The gateway has no `/api/**` route for this service and the Compose setup keeps its port internal. A browser using that stack needs a configured proxy or published route before using these screens. Keep resource calls on a separate configured base. Do not send access tokens to arbitrary file URLs.

IDs for categories, tags and resources are strings. Fetch category and tag choices before building the resource form.

### Categories

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /api/categories` | Direct | List all | 200 Category[] |
| `GET /api/categories/{id}` | Direct | Load one by ID | 200 Category |
| `POST /api/categories` | Direct | Create with the JSON below | 201 Category |
| `PUT /api/categories/{id}` | Direct | Edit with the JSON below | 200 Category |
| `DELETE /api/categories/{id}` | Direct | Delete by ID | 204 empty |

```json
{"name":"Visual supports","description":"Images for daily routines"}
```

### Tags

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /api/tags` | Direct | List all | 200 Tag[] |
| `GET /api/tags/{id}` | Direct | Load one by ID | 200 Tag |
| `POST /api/tags` | Direct | Create with the JSON below | 201 Tag |
| `PUT /api/tags/{id}` | Direct | Edit with the JSON below | 200 Tag |
| `DELETE /api/tags/{id}` | Direct | Delete by ID | 204 empty |

```json
{"name":"water"}
```

### Library

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /api/resources` | Direct | List with optional `?category=cat1&type=IMAGE&title=Water` | 200 Resource[] |
| `GET /api/resources/{id}` | Direct | Load one by ID | 200 Resource |
| `POST /api/resources` | Direct | Create with the JSON below | 201 Resource |
| `PUT /api/resources/{id}` | Direct | Edit with the JSON below | 200 Resource |
| `DELETE /api/resources/{id}` | Direct | Delete by ID | 204 empty |
| `GET /api/resources/statistics/{resourceId}` | Direct | Load usage statistics | 200 Statistics |
| `GET /api/resources/recommendations/course/{courseId}` | Direct | Rank resources for a numeric course ID | 200 ResourceSuggestion[] |

```json
{
  "title":"Water","description":"A glass of water","type":"IMAGE","level":"FACILE",
  "ageMin":4,"ageMax":10,"categoryId":"cat1","tagIds":["tag1"],
  "files":[{"fileName":"water.png","url":"https://example.org/water.png","type":"IMAGE","size":12500}]
}
```

Use the category ID for `category`. Types are `IMAGE`, `VIDEO`, `DOCUMENT` and `EXERCISE`. Levels are `FACILE`, `MOYEN` and `DIFFICILE`. A Resource includes `createdAt`. Send metadata and URLs in JSON. There is no multipart upload controller here.

Statistics include `resourceId, totalConsultations, totalDuration, averageDuration, lastConsultation`. ResourceSuggestion contains `resource, score, reasons`.

### Legacy authenticated resource routes

These controllers expect an Authorization bearer header and still call the removed user service. Keep their UI disabled in this stack. The success column describes the intended contract if that dependency is restored.

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /api/resources/recommendations/me` | Blocked | Optional `?age=8` | 200 ResourceSuggestion[] |
| `POST /api/resources/consultations` | Blocked | Record resource usage with the body below | 201 ResourceConsultation |
| `GET /api/resources/learning-plan/{childId}` | Blocked | Numeric child ID | 200 LearningPlan |
| `GET /api/resources/pedagogical-report/{childId}` | Blocked | Numeric child ID | 200 PedagogicalReport |

```json
{"resourceId":"res1","childId":"23","dateConsultation":"2030-05-01T11:00:00","duration":120}
```

ResourceConsultation includes the submitted fields and an ID. LearningPlan includes `childId, requestedBy, role, averageProgress, averageMastery, weakCompetences, courses, recommendation`. PedagogicalReport includes `childId, requestedBy, totalEvaluations, totalGameSessions, averageEvaluationScore, averageGameScore, globalScore, performanceLevel, strengths, difficulties, recommendedResources, recommendation`.

## Diagnostics

| Request | Access | Input and use | Success |
|---|---|---|---|
| `GET /events/ping` | Member | Check event-server | 200 text |
| `GET /games/ping` | Open | Check game-service | 200 text |
| `GET /cours/health` | Open | Check cours-service | 200 JSON health object |
| `GET /consultations/instance` | Open | Identify the responding consultation instance | 200 text |
| `GET /communications/pictograms/instance` | Open | Identify the responding communication instance | 200 text |
| `GET /health` | Direct | Schedule process only, use its assigned port | 200 `{"status":"UP","service":"schedule-service"}` |
| `GET /info` | Direct | Schedule process only | 200 name, description, version |
| `ANY /fallback/ms` | Open | Gateway fallback, no frontend action needed | 503 JSON with `message` |

### API explorers and discovery

For each service slug below, the gateway forwards `GET /v3/api-docs/{service}` for OpenAPI JSON and `GET /swagger-ui/{service}/index.html` for the UI and related assets. For example, try [game OpenAPI](http://localhost:8085/v3/api-docs/game-service).

| Gateway prefix | Documentation slug |
|---|---|
| `/events` | `event-service` |
| `/games` | `game-service` |
| `/cours` | `cours-service` |
| `/consultations` | `consultation-service` |
| `/communications` | `communication-service` |
| `/schedule` | `schedule-service` has proxy rules but the Express server defines no Swagger handlers. |

For local discovery troubleshooting, request `GET /eureka/apps` with `Accept: application/json` on `http://localhost:8761` and `http://localhost:8762`. Check that the target service instances are UP. The frontend should use the gateway even when Eureka lists multiple instances.

### Quick integration check

1. Set a Postman variable `baseUrl` to `http://localhost:8085`. Send `GET {{baseUrl}}/games/ping` and expect text.
2. Set Bearer Token to a member's access token. Send `GET {{baseUrl}}/events/events` and select a future event with room.
3. Send `POST {{baseUrl}}/events/registrations/me` with raw JSON `{"eventId":42}`, substituting that event's ID. Save the returned registration ID and user ID.
4. Verify the record with `GET {{baseUrl}}/events/registrations/me`, then check `GET {{baseUrl}}/schedule/events/{userId}` after message delivery.
5. Send `DELETE {{baseUrl}}/events/registrations/me/{id}` with the registration ID. Expect an empty 204, a cancelled personal record, and eventual disappearance from the event schedule.
6. Choose an existing game from `GET {{baseUrl}}/games/games`. Send `POST {{baseUrl}}/games/sessions/me` with `{"gameId":7,"score":85}` using its ID. Verify with `GET {{baseUrl}}/games/sessions/me?gameId=7`. Use test accounts and data because these steps persist changes.

### Source references

Check [gateway routes](../Backend/gateway/src/main/resources/application.properties), [JWT flow](../Backend/gateway/jwt-logic.md), [event endpoints](../Backend/event-server/endpoint.md), [game endpoints](../Backend/game-service/API_ENDPOINTS.md), [schedule handlers](../Backend/schedule-service/server.js) and [Compose network settings](../Backend/docker-compose.yml) when updating this guide. The inventory covers application controllers and Express handlers. Library management endpoints and external identity-provider APIs are outside that inventory.
