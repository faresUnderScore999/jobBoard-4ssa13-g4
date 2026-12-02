# Game Service - API Endpoints

`game-service` is a Spring Boot microservice of the **AutismCare** platform. It manages mini-games, game levels, play sessions, and rewards for children.

- **Base path:** all endpoints are prefixed with `/api`
- **Service registration:** registers with Netflix Eureka (`http://localhost:8761/eureka/` and `http://localhost:8762/eureka/`)
- **Database:** PostgreSQL (Neon) via Spring Data JPA, `ddl-auto=update`
- **Actuator:** `/actuator/health` and `/actuator/info` exposed

---

## Table of Contents

1. [Health / Info](#health--info)
2. [Games (`/api/games`)](#games-apigames)
3. [Levels (`/api/levels`)](#levels-apilevels)
4. [Rewards (`/api/rewards`)](#rewards-apirewards)
5. [Sessions (`/api/sessions`)](#sessions-apisessions)
6. [Data Models](#data-models)
7. [Status Codes](#status-codes)
8. [Running the Service](#running-the-service)

---

## Health / Info

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/actuator/health` | Service health | `200` |
| `GET` | `/actuator/info` | Application info (name, description, version) | `200` |
| `GET` | `/api/ping` | Simple liveness check ("game-service is up") | `200` |

---
## Games (`/api/games`)

CRUD operations for games, plus navigation to related levels and sessions.

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/api/games` | List all games | `200` |
| `GET` | `/api/games/{id}` | Get a game by ID | `200`, `404` |
| `POST` | `/api/games` | Create a new game | `201`, `400` |
| `PUT` | `/api/games/{id}` | Update an existing game | `200`, `400`, `404` |
| `DELETE` | `/api/games/{id}` | Delete a game by ID | `204`, `404` |
| `GET` | `/api/games/{gameId}/levels` | List all levels of a game | `200`, `404` |
| `GET` | `/api/games/{gameId}/sessions` | List all sessions of a game | `200`, `404` |

### Examples

**List games** — `GET /api/games`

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

**Get a game** — `GET /api/games/1`

Response (`200`):
```json
{
  "id": 1,
  "title": "Memory Match",
  "category": "Memory",
  "minLevel": 1
}
```

**Create a game** — `POST /api/games`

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

**Update a game** — `PUT /api/games/3`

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

**Delete a game** — `DELETE /api/games/3`

Response: `204 No Content` (empty body).

**List levels of a game** — `GET /api/games/1/levels`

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

**List sessions of a game** — `GET /api/games/1/sessions`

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
## Levels (`/api/levels`)

CRUD operations for game levels.

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/api/levels` | List all levels (optional `?gameId=` filter) | `200` |
| `GET` | `/api/levels/{id}` | Get a level by ID | `200`, `404` |
| `POST` | `/api/levels` | Create a new level | `201`, `400` |
| `PUT` | `/api/levels/{id}` | Update an existing level | `200`, `400`, `404` |
| `DELETE` | `/api/levels/{id}` | Delete a level by ID | `204`, `404` |

### Examples

**List all levels** — `GET /api/levels`

Response (`200`):
```json
[
  { "id": 1, "gameId": 1, "difficulty": 1 },
  { "id": 2, "gameId": 1, "difficulty": 2 },
  { "id": 3, "gameId": 2, "difficulty": 1 }
]
```

**Filter levels by game** — `GET /api/levels?gameId=1`

Response (`200`):
```json
[
  { "id": 1, "gameId": 1, "difficulty": 1 },
  { "id": 2, "gameId": 1, "difficulty": 2 }
]
```

**Create a level** — `POST /api/levels`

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

## Rewards (`/api/rewards`)

CRUD operations for rewards (badges/achievements unlocked by scores).

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/api/rewards` | List all rewards | `200` |
| `GET` | `/api/rewards/{id}` | Get a reward by ID | `200`, `404` |
| `POST` | `/api/rewards` | Create a new reward | `201`, `400` |
| `PUT` | `/api/rewards/{id}` | Update an existing reward | `200`, `400`, `404` |
| `DELETE` | `/api/rewards/{id}` | Delete a reward by ID | `204`, `404` |

### Examples

**List rewards** — `GET /api/rewards`

Response (`200`):
```json
[
  { "id": 1, "label": "Badge Niveau 1", "threshold": 100 },
  { "id": 2, "label": "Badge Niveau 2", "threshold": 500 },
  { "id": 3, "label": "Badge Niveau 3", "threshold": 1000 }
]
```

**Create a reward** — `POST /api/rewards`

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
## Sessions (`/api/sessions`)

CRUD operations for play sessions (a recorded game with a child's score).

| Method | Endpoint | Description | Status |
|--------|----------|-------------|--------|
| `GET` | `/api/sessions` | List all sessions (optional `?gameId=` filter) | `200` |
| `GET` | `/api/sessions/{id}` | Get a session by ID | `200`, `404` |
| `POST` | `/api/sessions` | Record a new play session | `201`, `400`, `404` |
| `PUT` | `/api/sessions/{id}` | Update an existing session | `200`, `400`, `404` |
| `DELETE` | `/api/sessions/{id}` | Delete a session by ID | `204`, `404` |

### Examples

**List all sessions** — `GET /api/sessions`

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

**Filter sessions by game** — `GET /api/sessions?gameId=1`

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

**Record a session** — `POST /api/sessions`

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

## Running the Service

```powershell
# From the game-service directory
cd C:\Users\HP\Documents\jobBoard-4ssa13-g4\Backend\game-service
./mvnw spring-boot:run
```

The service picks a random port (`server.port=0`) and registers itself with Eureka. Check the log for the assigned port, or query Eureka at `http://localhost:8761/eureka/apps`.