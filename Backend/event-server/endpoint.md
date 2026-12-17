# Event Server API Endpoints

Use the gateway base URL `http://localhost:8085`. All paths below include `/events`.
In Postman, select **Authorization → Bearer Token** and paste a Keycloak access
token. The curl examples read the same token from `$TOKEN`.

## Synchronous event features

| Method | Gateway path | Gateway roles | Service called via OpenFeign and Eureka |
|---|---|---|---|
| GET | [`/events/recommendations/{childId}`](#recommend-available-events) | `admin`, `specialist`, `educator`, `parent`, `child` | `schedule-service` |
| POST | [`/events/events/{eventId}/courses`](#link-a-course-to-an-event) | `admin`, `specialist` | `cours-service` |

The gateway returns `401` for a missing or invalid token and `403` when the
token lacks an allowed role. Event-server waits for the downstream response
before returning recommendations or saving a course link.

## Health

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/events/ping` | Health check — returns `"event-server is up"` |

---

## Event Types

### List all event types
**`GET /events/event-types`**

Returns all event types.

**Response (200):**
```json
[
  { "id": 1, "name": "Conference" },
  { "id": 2, "name": "Workshop" }
]
```

### Get event type by ID
**`GET /events/event-types/{id}`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `id` | path | Event type ID |

**Response (200):**
```json
{ "id": 1, "name": "Conference" }
```

**Response (404):** Event type not found.

### Create event type
**`POST /events/event-types`**

**Request body:**
```json
{ "name": "Hackathon" }
```

**Response (201):** Created event type with `Location` header.

### Update event type
**`PUT /events/event-types/{id}`**

**Request body:**
```json
{ "name": "Updated Conference" }
```

**Response (200):** Updated event type.

**Response (404):** Event type not found.

### Delete event type
**`DELETE /events/event-types/{id}`**

**Response (204):** Deleted successfully.

**Response (404):** Event type not found.

### Get events under an event type
**`GET /events/event-types/{id}/events`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `id` | path | Event type ID |

**Response (200):** List of events categorized under this type.

---

## Events

### List all events
**`GET /events/events`**

Returns all events.

**Response (200):**
```json
[
  {
    "id": 1,
    "title": "Tech Conference 2026",
    "startAt": "2026-12-01T09:00:00",
    "location": "Main Hall",
    "capacity": 200,
    "eventTypeId": 1,
    "linkedGameIds": [10, 11]
  }
]
```

### Recommend available events
**`GET /events/recommendations/{childId}`**

Use the same identifier for `childId` as the registration's `userId`. No request
body is required.

```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8085/events/recommendations/user-123
```

Event-server calls `GET /schedule/{childId}` on `schedule-service` to check both
appointments and events. It excludes an event if any of these conditions apply.

- The event has already started.
- Active registrations have reached the event's capacity.
- The child already has an active registration for the event.
- A schedule entry starts at exactly the same time as the event.

Pending and confirmed registrations count as active. Cancelled and deleted
registrations do not. Event-server converts schedule timestamps to the event
time zone (`events.time-zone`, default `Africa/Tunis`). For example, a schedule
entry at `09:00Z` blocks a `10:00` event in Tunis but leaves a `10:01` event eligible.

**200 OK** returns events ordered by start time, or `[]` if none qualify.

```json
[
  {
    "id": 1,
    "title": "Painting Workshop",
    "startAt": "2030-05-01T10:01:00",
    "location": "Studio",
    "capacity": 20,
    "eventTypeId": 2,
    "linkedGameIds": []
  }
]
```

**503 Service Unavailable** means the child's schedule could not be retrieved.

### Get event by ID
**`GET /events/events/{id}`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `id` | path | Event ID |

**Response (200):** Event object.

**Response (404):** Event not found.

### Create event
**`POST /events/events`**

**Request body:**
```json
{
  "title": "Tech Conference 2026",
  "startAt": "2026-12-01T09:00:00",
  "location": "Main Hall",
  "capacity": 200,
  "eventTypeId": 1
}
```

**Response (201):** Created event with `Location` header.

### Update event
**`PUT /events/events/{id}`**

**Request body:** Same fields as create.

**Response (200):** Updated event.

**Response (404):** Event not found.

### Delete event
**`DELETE /events/events/{id}`**

**Response (204):** Deleted successfully.

**Response (404):** Event not found.

### Get registrations for an event
**`GET /events/events/{id}/registrations`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `id` | path | Event ID |

**Response (200):** List of registrations for this event.

### Link a course to an event
**`POST /events/events/{eventId}/courses`**

Use an existing event ID in the path. In Postman, choose **Body → raw → JSON**
and send one positive course ID per request.

```json
{ "courseId": 5 }
```

```bash
curl -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"courseId":5}' http://localhost:8085/events/events/1/courses
```

Event-server checks the event, then calls `GET /cours/courses/{id}` on
`cours-service` to validate the course before saving the link. Repeat the POST
with a different course ID to add another course.

**200 OK** returns all linked course IDs in ascending order. In this example,
the event already had course 3 when the caller added course 5.

```json
{
  "eventId": 1,
  "eventTitle": "Painting Workshop",
  "linkedCourseIds": [3, 5]
}
```

| Status | Reason |
|---|---|
| 400 | Missing, invalid or non-positive `courseId` |
| 404 | Event or course does not exist |
| 409 | Course is already linked to this event |
| 503 | Course service is unavailable or returned an invalid course |

The standard event response omits `linkedCourseIds`. There is no separate GET
endpoint for linked courses.

### Look up events by game

Both GET routes include past and upcoming events. When calling through the
gateway, use a token with any of the five event read roles listed above.

| Path | HTTP 200 response |
|---|---|
| `/events/events/by-game/{gameId}` | Event objects ordered by start time, or `[]` if no links exist |
| `/events/events/by-game/{gameId}/exists` | For example, `{"gameId":5,"linked":true}` when any event references game 5 |

These queries check event links only. Game-service checks the game exists
before listing events or attempting deletion. On a `game.deactivated` message
such as `{"gameId":5}`, event-server removes all rows for game 5 from
`event_linked_games`. Events and links to other games remain intact.

### Link games to an event
**`POST /events/events/{eventId}/games`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `eventId` | path | Event ID |

**Request body:** List of game IDs
```json
[10, 11]
```

**Response (200):** Games linked successfully. An async RabbitMQ message is sent to the game-service to mark the games as active.

**Response (404):** Event not found.

---

## Registrations

### List all registrations
**`GET /events/registrations`**

Returns all registrations.

**Response (200):**
```json
[
  { "id": 1, "eventId": 1, "userId": "user-123", "status": "CONFIRMED" }
]
```

### Get registration by ID
**`GET /events/registrations/{id}`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `id` | path | Registration ID |

**Response (200):** Registration object.

**Response (404):** Registration not found.

### Create registration
**`POST /events/registrations`**

**Request body:**
```json
{ "eventId": 1, "userId": "user-123", "status": "CONFIRMED" }
```

**Response (201):** Created registration with `Location` header.

### Update registration
**`PUT /events/registrations/{id}`**

**Request body:** Same fields as create.

**Response (200):** Updated registration.

**Response (404):** Registration not found.

### Delete registration
**`DELETE /events/registrations/{id}`**

**Response (204):** Deleted successfully.

**Response (404):** Registration not found.

### Get registrations by event ID
**`GET /events/registrations/events/{eventId}`**

| Parameter | Type | Description |
|-----------|------|-------------|
| `eventId` | path | Event ID |

**Response (200):** List of registrations for the given event.

---

## Data Models

### EventType
| Field | Type | Description |
|-------|------|-------------|
| `id` | Long | Primary key |
| `name` | String | Event type name |

### Event
| Field | Type | Description |
|-------|------|-------------|
| `id` | Long | Primary key |
| `title` | String | Event title |
| `startAt` | LocalDateTime | Start date/time (ISO-8601) |
| `location` | String | Event location |
| `capacity` | int | Maximum attendees |
| `eventTypeId` | Long | FK to event type |
| `linkedGameIds` | List<Long> | IDs of games linked to this event |

### Registration
| Field | Type | Description |
|-------|------|-------------|
| `id` | Long | Primary key |
| `eventId` | Long | FK to event |
| `userId` | String | User identifier |
| `status` | String | Registration status (e.g. CONFIRMED, PENDING, CANCELLED) |

---

## Relationships

- `Event` **N → N** `Course` (IDs stored in `event_linked_courses`)
- `EventType` **1 → N** `Event` (categorized as)
- `Event` **1 → N** `Registration` (has)
- `Event` **N → N** `Game` (linked via `linkedGameIds`)

## Schedule synchronization

Creating an event alone sends no notification. Creating a registration with
`POST /events/registrations` adds the event to `GET /schedule/{userId}` asynchronously,
including when the registration is `PENDING`. The registration's `userId` must be
the child's schedule identifier. Updating the registration or event refreshes
the entry. Cancellation or deletion removes it from the visible schedule.
Use `GET /schedule/events/{userId}` to see only event registrations.

The same transaction saves the registration change and an `event_schedule_outbox`
row. Every two seconds the publisher sends committed changes to RabbitMQ on
`event.registration` and removes each row after broker confirmation. A successful
registration response can arrive before the schedule updates. Existing registrations
are synchronized on their next update. The game activation queue is unchanged.
