# Schedule Service — Documentation

**Path:** `Backend/schedule-service/`  
**Tech stack:** Node.js 24, Express, PostgreSQL (Neon cloud), RabbitMQ (amqplib), Eureka (direct HTTP registration)  
**Endpoint:** `http://localhost:<RANDOM_PORT>` (random port assigned at startup)  
**Gateway route:** `http://localhost:8085/schedule/**` (via `SCHEDULE-SERVICE` route)

---

## Table of Contents

1. [Overview](#overview)
2. [Prerequisites & How to Run](#prerequisites--how-to-run)
3. [Synchronous (REST) Endpoints](#synchronous-rest-endpoints)
4. [Asynchronous Communication (RabbitMQ)](#asynchronous-communication-rabbitmq)
5. [Eureka Service Discovery](#eureka-service-discovery)
6. [Database Schema](#database-schema)
7. [Testing Guide](#testing-guide)

---

## 1. Overview

The schedule-service is a Node.js microservice that consumes asynchronous RabbitMQ events published by the consultation-service, event-server and game-service and manages child appointment, event and game schedules in a PostgreSQL database.

It is a **consumer only** — it listens to three RabbitMQ queues:
- `consultation.confirmed` → adds the appointment to the `schedule` table
- `consultation.cancelled` → removes the appointment from the `schedule` table
- `event.registration` → updates the child’s event schedule
- `game.played` → adds the game session to the `game_schedule` table

---

## 2. Prerequisites & How to Run

### Prerequisites

| Component | Status | Default |
|-----------|--------|---------|
| Eureka Server | Required | `http://localhost:8761/` |
| RabbitMQ | Required | `localhost:5672`, guest/guest |
| PostgreSQL (Neon) | Required | Cloud DB via `DATABASE_URL` |

### Install dependencies
```bash
cd /home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/schedule-service
npm install
```

### Start the service
```bash
cd /home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/schedule-service
node server.js
```

The service picks a random port at startup (`PORT=0`). Check the console log for the assigned port, or query Eureka: `http://localhost:8761/eureka/apps/SCHEDULE-SERVICE`.

Database credentials (Neon PostgreSQL) and RabbitMQ credentials are hardcoded in `server.js`. No `.env` file is required.

---

## 3. Synchronous (REST) Endpoints

All endpoints return JSON.

| Method | Endpoint | Role | Codes |
|--------|----------|------|-------|
| `GET` | `/health` | Service health check | 200 |
| `GET` | `/info` | Service metadata | 200 |
| `GET` | `/schedule/:childId` | List appointments and event registrations by start time | 200, 500 |
| `GET` | `/schedule/events/:childId` | List only this child’s events by start time | 200, 500 |
| `GET` | `/schedule/games/:childId` | List scheduled game sessions for a child | 200, 500 |

### Example — Health check
```bash
curl http://localhost:<PORT>/health
# Response: {"status":"UP","service":"schedule-service"}
```

### Example — Info
```bash
curl http://localhost:<PORT>/info
# Response: {"name":"schedule-service","description":"Gestion du planning des enfants","version":"1.0.0-SNAPSHOT"}
```

### Example — Get child's schedule
```bash
curl http://localhost:<PORT>/schedule/child123
# Response: [{ "id": 1, "appointment_id": "...", "child_id": "child123", ... }]
```

### Example — Get a child's events through the gateway

```bash
curl http://localhost:8085/schedule/events/user-123
```

Returns event registrations in ascending start time order, including pending and
confirmed registrations. Cancelled and deleted registrations are hidden. The response
is an empty array when no events match.

### Example — Get child's game schedule
```bash
curl http://localhost:<PORT>/schedule/games/child123
# Response: [{ "id": 1, "session_id": "...", "child_id": "child123", "game_id": "...", "score": 85, ... }]
```

---

## 4. Asynchronous Communication (RabbitMQ)

The schedule-service is a **consumer** of three durable RabbitMQ queues:

| Queue | Event | Action |
|-------|-------|--------|
| `consultation.confirmed` | `ConsultationConfirmed` | Insert appointment into `schedule` table |
| `consultation.cancelled` | `ConsultationCancelled` | Delete appointment from `schedule` table |
| `event.registration` | JSON registration snapshot | Update `event_schedule` if the revision is newer |
| `game.played` | `GamePlayed` | Insert game session into `game_schedule` table |

### Event message format (plain text)

**ConsultationConfirmed:**
```
EVENT=ConsultationConfirmed; appointmentId=<uuid>; parentId=...; childId=...; specialist=...; mode=...; startAt=...
```

**ConsultationCancelled:**
```
EVENT=ConsultationCancelled; appointmentId=<uuid>; parentId=...; childId=...; specialist=...; startAt=...; cancelReason=...; lateCancellation=...; slotReleased=true
```

**GamePlayed:**
```
EVENT=GamePlayed; sessionId=<uuid>; childId=...; gameId=...; score=...; playedAt=...
```

### Graceful degradation
If RabbitMQ is down, the service retries the connection every 5 seconds. The consultation-service also handles RabbitMQ being down gracefully (appointments are still saved; only a log warning is emitted).


---

## 5. Eureka Service Discovery

The schedule-service registers itself with both Eureka servers (`localhost:8761` and `localhost:8762`) using direct HTTP XML registration. It renews each registration every 30 seconds using the same instance ID. If Eureka has forgotten an instance, the service registers it again; if one peer is unavailable, the service continues syncing with the other and retries the unavailable peer.

- **App name:** `schedule-service`
- **Instance ID:** `schedule-service:<random>` (stable for the lifetime of the process)
- **Port:** The randomly assigned port (logged at startup)
- **Optional configuration:** `EUREKA_HOST` (defaults to `127.0.0.1`), `EUREKA_PORTS` (defaults to `8761,8762`)

You can verify registration via:
```bash
curl -s http://localhost:8761/eureka/apps | grep -i schedule
```

Verify that the instance remains listed after startup and that its port matches the service's `[schedule-service] Listening` log. An unavailable Eureka peer is logged and retried; it does not stop the service or prevent discovery through another healthy peer.

### Gateway route
A route has been added to `Backend/gateway/src/main/resources/application.properties`:

```properties
spring.cloud.gateway.server.webflux.routes[18].id=SCHEDULE-SERVICE
spring.cloud.gateway.server.webflux.routes[18].uri=lb://schedule-service
spring.cloud.gateway.server.webflux.routes[18].predicates[0].name=Path
spring.cloud.gateway.server.webflux.routes[18].predicates[0].args[pattern]=/schedule/**
```

> **Note:** The gateway must be restarted for the new route to take effect. Until then, call the schedule-service directly on its random port.

---

## 6. Database Schema

Table: `schedule`

| Column | Type | Description |
|--------|------|-------------|
| `id` | SERIAL PRIMARY KEY | Auto-increment ID |
| `appointment_id` | TEXT UNIQUE NOT NULL | Reference to consultation-service appointment |
| `child_id` | TEXT NOT NULL | Child identifier |
| `parent_id` | TEXT NOT NULL | Parent identifier |
| `specialist` | TEXT | Specialist name |
| `mode` | TEXT | Consultation mode (e.g., EN_LIGNE, PRESENTIEL) |
| `start_at` | TIMESTAMP | Appointment start time |
| `end_at` | TIMESTAMP | Appointment end time |
| `status` | TEXT DEFAULT 'SCHEDULED' | Schedule status |
| `created_at` | TIMESTAMP DEFAULT NOW() | Creation timestamp |

The table is created automatically on startup (`CREATE TABLE IF NOT EXISTS`).

Table: `game_schedule`

| Column | Type | Description |
|--------|------|-------------|
| `id` | SERIAL PRIMARY KEY | Auto-increment ID |
| `session_id` | TEXT UNIQUE NOT NULL | Reference to game-service session |
| `child_id` | TEXT NOT NULL | Child identifier |
| `game_id` | TEXT NOT NULL | Game identifier |
| `score` | INTEGER NOT NULL | Game score |
| `played_at` | TIMESTAMP | When the game was played |
| `entry_type` | TEXT DEFAULT 'game' | Entry type |
| `created_at` | TIMESTAMP DEFAULT NOW() | Creation timestamp |

The table is created automatically on startup (`CREATE TABLE IF NOT EXISTS`).

---

## 7. Testing Guide

### Step 1 — Confirm the service is running
```bash
curl http://localhost:<PORT>/health
# Expected: {"status":"UP","service":"schedule-service"}
```

### Step 2 — Trigger a Confirm event (via consultation-service)
```bash
# Book an appointment
curl -X POST http://localhost:8085/consultations/appointments \
  -H 'Content-Type: application/json' \
  -d '{"specialistId":"<SPECIALIST_ID>","parentId":"parent456","childId":"child123","startAt":"2026-12-20T10:00:00","endAt":"2026-12-20T11:00:00","mode":"EN_LIGNE","reason":"test"}'

# Confirm the appointment (triggers ConsultationConfirmed -> schedule-service adds to DB)
curl -X PATCH http://localhost:8085/consultations/appointments/<APPOINTMENT_ID>/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONFIRME"}'
```

### Step 3 — Verify schedule entry
```bash
curl http://localhost:<PORT>/schedule/child123
# Expected: appointment entry with appointment_id matching the confirmed RDV
```

### Step 4 — Trigger a Cancel event
```bash
curl -X PATCH http://localhost:8085/consultations/appointments/<APPOINTMENT_ID>/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"ANNULE","cancelReason":"test cancel"}'
```

### Step 5 — Verify schedule entry removed
```bash
curl http://localhost:<PORT>/schedule/child123
# Expected: [] (empty array)
```

### Step 6 — Verify RabbitMQ consumption
```bash
# Check queue message counts (should be 0 for confirmed/cancelled/game.played)
curl -s -u guest:guest http://localhost:15672/api/queues | python3 -c "
import sys,json
for q in json.load(sys.stdin):
    if q['name'] in ('consultation.confirmed','consultation.cancelled','game.played'):
        print(f\"{q['name']}: {q['messages']} msgs, {q['consumers']} consumer(s)\")
"

### Step 7 — Trigger a GamePlayed event (via game-service)
```bash
# Record a game session (triggers GamePlayed -> schedule-service adds to game_schedule)
curl -X POST http://localhost:8085/games/sessions \
  -H 'Content-Type: application/json' \
  -d '{"childId":"child123","score":85,"playedAt":"2026-12-20T14:00:00","gameId":2,"rewardId":null}'

# Verify game schedule entry
curl http://localhost:<PORT>/schedule/games/child123
# Expected: game session entry with session_id matching the created session
```

---

## Related documents

- [`Backend/endpoint.md`](file:///home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/endpoint.md) — Platform-wide API documentation (inter-service async contracts).
- [`Backend/consultation-service/test-scenario-async-rabbitmq.md`](file:///home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/consultation-service/test-scenario-async-rabbitmq.md) — Async RabbitMQ test scenario executed against consultation-service.
- [`Backend/RabbitMQ/README.md`](file:///home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/RabbitMQ/README.md) — RabbitMQ setup and configuration.


## Event registrations

`GET /schedule/:childId` returns appointments and events ordered by `start_at`.
Use `entry_type` to distinguish `appointment` from `event`. For events, the identifier is
`registration_id`. The registration's `userId` supplies `child_id`.

```json
{
  "entry_type": "event",
  "registration_id": "12",
  "event_id": "8",
  "child_id": "child-1",
  "title": "Painting",
  "location": "Studio",
  "start_at": "2027-05-01T10:00:00.000Z",
  "status": "PENDING"
}
```

The durable `event.registration` queue carries JSON snapshots with `registrationId`,
`revision`, `eventId`, `childId`, `title`, `location`, `startAt` and `status`.
The consumer acknowledges each message after the database write. Each registration
has one row. Cancelled and deleted rows stay hidden so older deliveries cannot
restore them. A later confirmation makes the event visible again.
