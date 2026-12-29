# Game Service - API Endpoints

`game-service` is a Spring Boot microservice of the **AutismCare** platform. It manages mini-games, game levels, play sessions, and rewards for children.

- **Base path:** all endpoints are prefixed with `/games`
- **Service registration:** registers with Netflix Eureka (`http://localhost:8761/eureka/` and `http://localhost:8762/eureka/`)
- **Database:** PostgreSQL (Neon) via Spring Data JPA, `ddl-auto=update`
- **Actuator:** `/actuator/health` and `/actuator/info` exposed

---

## Table of Contents

1. [Health / Info](#health--info)
2. [Games (`/games/games`)](#games-gamesgames)
   - [Find events for a game](#find-events-for-a-game)
   - [Deactivate a game](#deactivate-a-game)
   - [Delete a game](#delete-a-game)
   - [Test the workflow in Postman](#test-the-workflow-in-postman)
3. [Levels (`/games/levels`)](#levels-gameslevels)
4. [Rewards (`/games/rewards`)](#rewards-gamesrewards)
5. [Sessions (`/games/sessions`)](#sessions-gamessessions)
   - [My sessions](#my-sessions)
   - [Test session ownership in Postman](#test-session-ownership-in-postman)
6. [Courses and exercises](#courses-and-exercises)
7. [Data Models](#data-models)
8. [Status Codes](#status-codes)
9. [Running the Service](#running-the-service)

---

## Health / Info

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/actuator/health` | Service health | `200` |
| `GET` | `/actuator/info` | Application info (name, description, version) | `200` |
| `GET` | `/games/ping` | Simple liveness check ("game-service is up") | `200` |

---
## Games (`/games/games`)

Use `http://localhost:8085` as the gateway base URL. The following operations
connect game-service with [event-server](../event-server/endpoint.md#look-up-events-by-game).

| Game-service request | Communication | Event-server endpoint or RabbitMQ queue |
|---|---|---|
| `GET /games/games/{id}/events` | Synchronous OpenFeign lookup | `GET /events/events/by-game/{gameId}` |
| `DELETE /games/games/{id}` | Synchronous OpenFeign deletion check | `GET /events/events/by-game/{gameId}/exists` |
| `PUT /games/games/{id}` with `active` changing from true to false | Asynchronous RabbitMQ cleanup | `game.deactivated` |

### Game endpoints

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/games/games` | List all games | `200` |
| `GET` | `/games/games/{id}` | Get a game by ID | `200`, `404` |
| `POST` | `/games/games` | Create a new game | `201`, `400` |
| `PUT` | `/games/games/{id}` | Update an existing game | `200`, `400`, `404` |
| `GET` | `/games/games/{id}/events` | List past and upcoming events linked to the game | `200`, `404`, `503` |
| `DELETE` | `/games/games/{id}` | Staff only. Check event links and delete the game | `204`, `401`, `403`, `404`, `409`, `503` |
| `GET` | `/games/games/{gameId}/levels` | List all levels of a game | `200`, `404` |
| `GET` | `/games/games/{gameId}/sessions` | Staff only. List all sessions of a game | `200`, `401`, `403` |

### Examples

**List games** — `GET /games/games`

Response (`200`):
```json
[
  {
    "id": 1,
    "title": "Memory Match",
    "category": "Memory",
    "minLevel": 1
  },
  {
    "id": 2,
    "title": "Emotion Puzzle",
    "category": "Emotion",
    "minLevel": 2
  }
]
```

**Get a game** — `GET /games/games/1`

Response (`200`):
```json
{
  "id": 1,
  "title": "Memory Match",
  "category": "Memory",
  "minLevel": 1
}
```

**Create a game** — `POST /games/games`

Request body:
```json
{
  "title": "Shape Sorter",
  "category": "Logic",
  "minLevel": 1
}
```

Response (`201`):
```json
{
  "id": 3,
  "title": "Shape Sorter",
  "category": "Logic",
  "minLevel": 1
}
```

**Update a game** — `PUT /games/games/3`

Request body:
```json
{
  "id": 3,
  "title": "Shape Sorter Deluxe",
  "category": "Logic",
  "minLevel": 2
}
```

Response (`200`): the updated `Game` object.

### Find events for a game

`GET /games/games/3/events` checks that game 3 exists, then calls
`GET /events/events/by-game/3` on event-server through OpenFeign. It returns
an array of past and upcoming events sorted by start time. An unlinked game
returns `[]`. A missing game returns 404 and an unavailable event-server returns 503.

Example response for an event that includes games 3 and 8 (HTTP 200)

```json
[
  {
    "id": 12,
    "title": "Memory Workshop",
    "startAt": "2030-05-10T10:00:00",
    "location": "Tunis",
    "capacity": 20,
    "eventTypeId": 2,
    "linkedGameIds": [3, 8]
  }
]
```

### Deactivate a game

Send `PUT /games/games/3` with this JSON body. Omitted fields retain their values.

```json
{"active": false}
```

Each transition from active to inactive records a message in
`game_deactivation_outbox` in the same transaction as the update. The publisher
checks every two seconds and retries unconfirmed messages. The `game.deactivated`
RabbitMQ consumer in event-server removes the game's links from all events,
including past events. The update returns 200 before cleanup necessarily finishes.
Check `GET /games/games/3/events` for an empty list before deleting.

For game 3, the queue payload is `{"gameId":3}`. Event-server removes game 3
from event 12 and preserves game 8 and the event itself. Repeating the PUT
while game 3 is already inactive does not publish another message.

### Delete a game

`DELETE /games/games/3` calls `GET /events/events/by-game/3/exists` synchronously.
Use an `admin` or `specialist` Bearer token for this operation.
Any link, even to a past event, blocks deletion with 409. If event-server cannot
confirm the game is unlinked, deletion fails with 503. A missing game returns 404.
A successful delete removes the game and its levels and sessions and returns 204.

Example internal response from event-server when deletion is blocked

```json
{"gameId": 3, "linked": true}
```

Game-service returns HTTP 409 to the caller in this case.

### Test the workflow in Postman

Use an admin or specialist token for DELETE. Use a disposable active game linked to at least one event. Replace `3` with its
ID and set the Postman variable `baseUrl` to `http://localhost:8085`.

1. Send `GET {{baseUrl}}/games/games/3/events`. Confirm the array contains the linked event.
2. Send `DELETE {{baseUrl}}/games/games/3`. Expect 409 while the link exists.
3. Send `PUT {{baseUrl}}/games/games/3` with **Body → raw → JSON** set to `{"active":false}`. Expect 200.
4. Repeat the GET until it returns `[]`. If links remain, check the `game.deactivated` queue and event-server consumer.
5. To remove the test game, repeat the DELETE. Expect 204 with an empty body.

### Related levels and sessions

**List levels of a game** — `GET /games/games/1/levels`

Response (`200`):
```json
[
  {
    "id": 1,
    "gameId": 1,
    "difficulty": 1
  }
]
```

**List sessions of a game (staff only)** — `GET /games/games/1/sessions`

Response (`200`):
```json
[
  {
    "id": 10,
    "childId": "child123",
    "score": 850,
    "playedAt": "2023-11-15T16:30:00",
    "gameId": 1,
    "rewardId": 5
  }
]
```
## Levels (`/games/levels`)

CRUD operations for game levels.

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/games/levels` | List all levels (optional `?gameId=` filter) | `200` |
| `GET` | `/games/levels/{id}` | Get a level by ID | `200`, `404` |
| `POST` | `/games/levels` | Create a new level | `201`, `400` |
| `PUT` | `/games/levels/{id}` | Update an existing level | `200`, `400`, `404` |
| `DELETE` | `/games/levels/{id}` | Delete a level by ID | `204`, `404` |

### Examples

**List all levels** — `GET /games/levels`

Response (`200`):
```json
[
  { "id": 1, "gameId": 1, "difficulty": 1 },
  { "id": 2, "gameId": 1, "difficulty": 2 },
  { "id": 3, "gameId": 2, "difficulty": 1 }
]
```

**Filter levels by game** — `GET /games/levels?gameId=1`

Response (`200`):
```json
[
  { "id": 1, "gameId": 1, "difficulty": 1 },
  { "id": 2, "gameId": 1, "difficulty": 2 }
]
```

**Create a level** — `POST /games/levels`

Request body:
```json
{
  "gameId": 1,
  "difficulty": 3
}
```

Response (`201`):
```json
{
  "id": 4,
  "gameId": 1,
  "difficulty": 3
}
```

## Rewards (`/games/rewards`)

CRUD operations for rewards (badges/achievements unlocked by scores).

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/games/rewards` | List all rewards | `200` |
| `GET` | `/games/rewards/{id}` | Get a reward by ID | `200`, `404` |
| `POST` | `/games/rewards` | Create a new reward | `201`, `400` |
| `PUT` | `/games/rewards/{id}` | Update an existing reward | `200`, `400`, `404` |
| `DELETE` | `/games/rewards/{id}` | Delete a reward by ID | `204`, `404` |

### Examples

**List rewards** — `GET /games/rewards`

Response (`200`):
```json
[
  { "id": 1, "label": "Badge Niveau 1", "threshold": 100 },
  { "id": 2, "label": "Badge Niveau 2", "threshold": 500 },
  { "id": 3, "label": "Badge Niveau 3", "threshold": 1000 }
]
```

**Create a reward** — `POST /games/rewards`

Request body:
```json
{
  "label": "Master Player",
  "threshold": 2000
}
```

Response (`201`):
```json
{
  "id": 4,
  "label": "Master Player",
  "threshold": 2000
}
```
## Sessions (`/games/sessions`)

### My sessions

Use the gateway at `http://localhost:8085`. Set **Authorization → Bearer Token**
to a Keycloak access token. The gateway and game-service validate the token.
Roles come from `resource_access.gateway.roles`. The five supported roles are
`admin`, `specialist`, `educator`, `parent` and `child`.

| Request | Who can use it | Result |
|---|---|---|
| `GET /games/sessions/me` | All five roles | 200 with the caller’s sessions in descending ID order, or `[]` |
| `GET /games/sessions/me?gameId=3` | All five roles | 200 with only the caller’s sessions for game 3 |
| `POST /games/sessions/me` | All five roles | 201 and a Location header pointing to the new session |
| `GET /games/sessions/{id}` | Owner, admin or specialist | 200 for an accessible session, otherwise 404 |
| `DELETE /games/sessions/me/{id}` | Owner only, including for staff | 204 on removal, otherwise 404 |

The server stores the verified JWT subject (`sub`) as `childId`. A parent’s token
identifies the parent. It grants no automatic access to a child’s records.
Older sessions appear only if their stored `childId` matches the subject.

For `POST /games/sessions/me`, send an existing game ID and a non-negative integer score.

```json
{"gameId": 3, "score": 850}
```

Example creation response with `Location: /games/sessions/42`

```json
{
  "id": 42,
  "childId": "a42f1c82-9d21-4567-b123-abc123456789",
  "score": 850,
  "playedAt": "2026-12-17T17:00:00",
  "gameId": 3,
  "rewardId": null
}
```

Game-service sets the play time and rejects supplied `id`, `childId`, `playedAt` or
`rewardId` values with 400. A missing game returns 404. The score is player-reported.
Creation publishes `game.played` through RabbitMQ. Deletion permanently removes
the session in game-service. It does not remove copies in other services, including
the separate game history in schedule-service.

### Test session ownership in Postman

Set `{{baseUrl}}` to `http://localhost:8085` and use two non-staff accounts A and B.

1. As A, POST the example body to `{{baseUrl}}/games/sessions/me` using an existing game ID. Verify 201 and save the returned session ID as `{{sessionId}}`.
2. As A, GET `{{baseUrl}}/games/sessions/me`. Check that the new session belongs to A.
3. As B, repeat the GET. A’s session must be absent.
4. As B, GET `{{baseUrl}}/games/sessions/{{sessionId}}` and DELETE `{{baseUrl}}/games/sessions/me/{{sessionId}}`. Both should return 404.
5. As A, repeat the DELETE. Expect 204. The subsequent GET by ID should return 404.
6. As B, GET `{{baseUrl}}/games/sessions`. Expect 403. Without a token, expect 401.

### Staff management

Only `admin` and `specialist` can list all sessions, list sessions by game, create
on behalf of others, edit a session, or delete any player's session. For staff
creation, set `childId` to the intended owner's Keycloak subject. Reports in
communication-service, consultation-service and resource-service that request
all sessions also require the calling user's staff token.


| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/games/sessions` | List all sessions (optional `?gameId=` filter) | `200` |
| `POST` | `/games/sessions` | Record a new play session | `201`, `400`, `404` |
| `PUT` | `/games/sessions/{id}` | Update an existing session | `200`, `400`, `404` |
| `DELETE` | `/games/sessions/{id}` | Delete a session by ID | `204`, `404` |

### Examples

**List all sessions** — `GET /games/sessions`

Response (`200`):
```json
[
  {
    "id": 10,
    "childId": "child123",
    "score": 850,
    "playedAt": "2023-11-15T16:30:00",
    "gameId": 1,
    "rewardId": 5
  }
]
```

**Filter sessions by game** — `GET /games/sessions?gameId=1`

Response (`200`):
```json
[
  {
    "id": 10,
    "childId": "child123",
    "score": 850,
    "playedAt": "2023-11-15T16:30:00",
    "gameId": 1,
    "rewardId": 5
  }
]
```

**Record a session** — `POST /games/sessions`

Request body:
```json
{
  "childId": "child123",
  "score": 850,
  "playedAt": "2023-11-15T16:30:00",
  "gameId": 1,
  "rewardId": 5
}
```

Response (`201`):
```json
{
  "id": 11,
  "childId": "child123",
  "score": 850,
  "playedAt": "2023-11-15T16:30:00",
  "gameId": 1,
  "rewardId": 5
}
```
## Courses and exercises

The **Games** page loads each tab on demand. Both requests are synchronous.
For each request, game-service calls both services through OpenFeign and Eureka.
Neither request takes a body or query parameters. A successful
request returns `200 OK` with a JSON array, including `[]` for an empty catalog.

| Gateway request | First call | Second call | Added response field |
|---|---|---|---|
| `GET /games/courses` | `cours-service` | `resource-service` | `suggestedExercises` |
| `GET /games/exercises` | `resource-service` | `cours-service` | `suggestedCourses` |

Both routes require a Keycloak access token with a `gateway` role of `admin`,
`specialist`, `educator`, `parent`, or `child`. In Swagger UI, select **Authorize**
and paste the token without the `Bearer` prefix.

- `cours-service` receives `GET /cours/courses` without a token.
- `resource-service` receives `GET /api/resources?type=EXERCISE` with the caller's bearer token.

Each entry includes up to three distinct titles from the other catalog, in
upstream order. Age ranges must share at least one year, including their endpoints.
Entries without matches have an empty suggestions array. These suggestions are
based on age alone. If either call fails, the request fails without partial results.

In **Games**, selecting a suggestion loads the opposite tab and filters its
entries by exact title. Suggestions contain titles only, so duplicate titles
can produce multiple matches. **Show all** clears the filter without another
request. If the title has disappeared, the tab displays an unavailable message.

### List courses

```sh
curl -H "Authorization: Bearer $TOKEN" http://localhost:8085/games/courses
```

Example response

```json
[
  {
    "id": 1,
    "title": "Shapes",
    "category": "Geometry",
    "level": "Beginner",
    "ageMin": 5,
    "ageMax": 9,
    "suggestedExercises": ["Match the shapes"]
  }
]
```

### List exercises

```sh
curl -H "Authorization: Bearer $TOKEN" http://localhost:8085/games/exercises
```

Example response

```json
[
  {
    "id": "abc",
    "title": "Match the shapes",
    "description": "Pair each shape with its outline.",
    "level": "FACILE",
    "ageMin": 5,
    "ageMax": 9,
    "suggestedCourses": ["Shapes"]
  }
]
```

Course IDs are numbers. Exercise IDs are strings. Both age limits are in years.

### Catalog errors

| Status | Cause |
|---|---|
| `401` | Missing or invalid token, or upstream authentication rejected |
| `403` | Missing required role or upstream access denied |
| `502` | The upstream call returned no response body |
| `503` | Other Feign failures, including timeouts and upstream server errors |

---

## Data Models

### Game

| Field | Type | Description |
|-------|------|-------------|
| `id` | `Long` | Primary key (auto-generated) |
| `title` | `String` | Game title |
| `category` | `String` | Game category |
| `minLevel` | `int` | Minimum recommended level |
| `active` | `boolean` | Defaults to false. Switching from true to false triggers event cleanup. |

### Level

| Field | Type | Description |
|-------|------|-------------|
| `id` | `Long` | Primary key (auto-generated) |
| `gameId` | `Long` | Reference to the parent game |
| `difficulty` | `int` | Difficulty of the level |

### Reward

| Field | Type | Description |
|-------|------|-------------|
| `id` | `Long` | Primary key (auto-generated) |
| `label` | `String` | Reward / badge label |
| `threshold` | `int` | Score threshold to unlock |

### Session

| Field | Type | Description |
|-------|------|-------------|
| `id` | `Long` | Primary key (auto-generated) |
| `childId` | `String` | Identifier of the child who played |
| `score` | `int` | Score achieved in the session |
| `playedAt` | `LocalDateTime` | When the session was played |
| `gameId` | `Long` | Reference to the game played |
| `rewardId` | `Long` | Reference to the reward unlocked (optional) |

## Status Codes

| Code | Meaning |
|------|---------|
| `200` | OK — request succeeded |
| `201` | Created — resource created successfully |
| `204` | No Content — deletion succeeded (empty body) |
| `400` | Bad Request — invalid input |
| `401` | Missing or invalid access token on a protected route |
| `403` | Missing required role |
| `404` | Missing resource or inaccessible personal session |
| `409` | Conflict — an event still references the game |
| `502` | Missing upstream catalog response body |
| `503` | Event lookup, link verification, or catalog request failed |

## Running the Service

```sh
# From the repository root
cd Backend/game-service
./mvnw spring-boot:run
```

The service picks a random port (`server.port=0`) and registers itself with Eureka. Check the log for the assigned port, or query Eureka at `http://localhost:8761/eureka/apps`.
