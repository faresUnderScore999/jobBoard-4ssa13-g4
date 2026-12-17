# Event Server API Endpoints

Base URL: `http://localhost:8085/events`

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

- `EventType` **1 → N** `Event` (categorized as)
- `Event` **1 → N** `Registration` (has)
- `Event` **N → N** `Game` (linked via `linkedGameIds`)

## Schedule synchronization

Creating an event alone sends no notification. Creating a registration with
`POST /events/registrations` adds the event to `GET /schedule/{userId}` asynchronously,
including when the registration is `PENDING`. The registration's `userId` must be
the child's schedule identifier. Updating the registration or event refreshes
the entry. Cancellation or deletion removes it from the visible schedule.

The same transaction saves the registration change and an `event_schedule_outbox`
row. Every two seconds the publisher sends committed changes to RabbitMQ on
`event.registration` and removes each row after broker confirmation. A successful
registration response can arrive before the schedule updates. Existing registrations
are synchronized on their next update. The game activation queue is unchanged.
