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
3. [Levels (`/games/levels`)](#levels-apilevels)
4. [Rewards (`/games/rewards`)](#rewards-apirewards)
5. [Sessions (`/games/sessions`)](#sessions-apisessions)
6. [Data Models](#data-models)
7. [Status Codes](#status-codes)
8. [Running the Service](#running-the-service)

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
| `DELETE` | `/games/games/{id}` | Delete a game after verifying that no events link to it | `204`, `404`, `409`, `503` |
| `GET` | `/games/games/{gameId}/levels` | List all levels of a game | `200`, `404` |
| `GET` | `/games/games/{gameId}/sessions` | List all sessions of a game | `200`, `404` |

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
Any link, even to a past event, blocks deletion with 409. If event-server cannot
confirm the game is unlinked, deletion fails with 503. A missing game returns 404.
A successful delete removes the game and its levels and sessions and returns 204.

Example internal response from event-server when deletion is blocked

```json
{"gameId": 3, "linked": true}
```

Game-service returns HTTP 409 to the caller in this case.

### Test the workflow in Postman

Use a disposable active game linked to at least one event. Replace `3` with its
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

**List sessions of a game** — `GET /games/games/1/sessions`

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

CRUD operations for play sessions (a recorded game with a child's score).

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/games/sessions` | List all sessions (optional `?gameId=` filter) | `200` |
| `GET` | `/games/sessions/{id}` | Get a session by ID | `200`, `404` |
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
| `404` | Not Found — resource does not exist |
| `409` | Conflict — an event still references the game |
| `503` | Service Unavailable — event lookup or link verification failed |

## Running the Service

```powershell
# From the game-service directory
cd C:\Users\HP\Documents\jobBoard-4ssa13-g4\Backend\game-service
./mvnw spring-boot:run
```

The service picks a random port (`server.port=0`) and registers itself with Eureka. Check the log for the assigned port, or query Eureka at `http://localhost:8761/eureka/apps`.