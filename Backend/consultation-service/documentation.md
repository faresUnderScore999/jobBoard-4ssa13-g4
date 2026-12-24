# Consultation Service — API Documentation

**Path:** `Backend/consultation-service/`  
**Base path (controllers):** `/consultations`  
**Base path (via gateway):** `/api/consultations` (see `endpoint.md`)  
**Tech stack:** Java 25, Spring Boot 4.2.0, Spring Data JPA, PostgreSQL (Neon cloud), Eureka service discovery, OpenFeign (synchronous inter-service calls), RabbitMQ (asynchronous event publishing), Resilience4j circuit breaker, Spring Actuator.

> **Port:** `server.port=0` → a random port is assigned at startup. Find the assigned port in the console logs or via Eureka: `http://localhost:8761/eureka/apps/CONSULTATION-SERVICE`.

---

## Table of Contents

1. [Prerequisites & How to Run](#prerequisites--how-to-run)
2. [Synchronous (REST) Endpoints](#synchronous-rest-endpoints)
   - [InstanceController](#instancecontroller)
   - [SpecialistController](#specialistcontroller)
   - [AppointmentController](#appointmentcontroller)
   - [ChildController](#childcontroller)
3. [Synchronous Inter-Service Communication (OpenFeign)](#synchronous-inter-service-communication-openfeign)
4. [Asynchronous Communication (RabbitMQ)](#asynchronous-communication-rabbitmq)
5. [Testing Guide — curl Examples](#testing-guide--curl-examples)
6. [HTTP Response Codes](#http-response-codes)

---

## 1. Prerequisites & How to Run

| Dependency | Purpose | Default |
|------------|---------|---------|
| Eureka Server | Service registration & discovery | `http://localhost:8761/` (also `http://127.0.0.1:8762/`) |
| RabbitMQ | Asynchronous event publishing (async only) | `localhost:5672`, guest/guest |
| PostgreSQL (Neon) | Persistence | Cloud DB configured in `application.properties` |

### Start RabbitMQ (required only for async tests)
```bash
docker compose -f /home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/RabbitMQ/docker-compose.yml up -d
```
Management UI: `http://localhost:15672` (guest/guest)

### Start the consultation-service
```bash
cd /home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/consultation-service
./mvnw spring-boot:run
```
Check the console log for the assigned random port, or query Eureka.

### Environment variables / `application.properties`
Located at `src/main/resources/application.properties`:
- `spring.datasource.*` — Neon PostgreSQL credentials
- `eureka.client.service-url.defaultZone` — Eureka endpoints
- `spring.rabbitmq.*` — `localhost:5672`, guest/guest
- `spring.cloud.openfeign.client.config.default.*` — Feign timeouts (2s connect / 3s read)
- `resilience4j.*` — Circuit breaker defaults

---

## 2. Synchronous (REST) Endpoints

All endpoints are HTTP request/response and return immediately. Controllers live in `com.example.consultation_service.controller`.

### 2.1 InstanceController

| Method | Endpoint | Role | Codes |
|--------|----------|------|-------|
| `GET` | `/consultations/instance` | Returns which instance answered + its port (useful for load-balancer / Eureka testing) | 200 |

**Example:**
```bash
curl http://localhost:<RANDOM_PORT>/consultations/instance
# Response: "consultation-service - port 58432"
```

### 2.2 SpecialistController

| Method | Endpoint | Role | Codes |
|--------|----------|------|-------|
| `GET` | `/consultations/specialists` | List all specialists | 200 |
| `GET` | `/consultations/specialists/{id}` | Get one specialist by UUID | 200, 404 |
| `POST` | `/consultations/specialists` | Create a specialist | 201 |
| `GET` | `/consultations/specialists/{id}/availabilities` | List a specialist's availability slots | 200 |
| `POST` | `/consultations/specialists/{id}/availabilities` | Add an availability slot for a specialist | 201, 400, 403, 409 |

**Example — Create a specialist:**
```bash
curl -X POST http://localhost:<PORT>/consultations/specialists \
  -H 'Content-Type: application/json' \
  -d '{
    "firstName": "Marie",
    "lastName": "Dubois",
    "specialty": "ORTHOPHONIE",
    "email": "marie.dubois@example.com"
  }'
```

**Example — Add an availability:**
```bash
curl -X POST http://localhost:<PORT>/consultations/specialists/<SPECIALIST_UUID>/availabilities \
  -H 'Content-Type: application/json' \
  -d '{
    "startAt": "2026-12-15T09:00:00",
    "endAt": "2026-12-15T12:00:00"
  }'
```


### 2.3 AppointmentController

| Method | Endpoint | Role | Codes |
|--------|----------|------|-------|
| `POST` | `/consultations/appointments` | Book a new appointment | 201, 400, 403, 404, 409 |
| `GET` | `/consultations/appointments?childId=` | Appointment history for a child | 200, 403 |
| `GET` | `/consultations/appointments/{id}` | Get one appointment by UUID | 200, 404 |
| `PUT` | `/consultations/appointments/{id}` | Update an existing appointment | 200, 400, 404, 409 |
| `PATCH` | `/consultations/appointments/{id}/status` | Confirm / finish / cancel an appointment (triggers async events) | 200, 403, 404, 409 |
| `DELETE` | `/consultations/appointments/{id}` | Delete an appointment | 204, 404 |
| `POST` | `/consultations/appointments/{id}/notes` | Add a follow-up note (triggers async event if visible to parent) | 201, 403, 404 |
| `GET` | `/consultations/appointments/{id}/notes` | List follow-up notes for an appointment | 200 |
| `GET` | `/consultations/appointments/{id}/preparation` | Preparation sheet (calls **cours-service** via OpenFeign) | 200 |

> Code 409 is returned if the time slot is already reserved.

**Example — Book an appointment:**
```bash
curl -X POST http://localhost:<PORT>/consultations/appointments \
  -H 'Content-Type: application/json' \
  -d '{
    "childId": "child123",
    "parentId": "parent456",
    "specialistId": "spec789",
    "startAt": "2026-12-15T10:00:00",
    "mode": "EN_LIGNE"
  }'

# Response 201 Created:
# { "appointmentId": "uuid-1234-5678", "status": "EN_ATTENTE" }
```

**Example — Confirm an appointment (triggers async `ConsultationConfirmed` event):**
```bash
APPOINTMENT_ID=<uuid-from-above>
curl -X PATCH http://localhost:<PORT>/consultations/appointments/$APPOINTMENT_ID/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONFIRME"}'
```

**Example — Cancel an appointment (triggers async `ConsultationCancelled` event):**
```bash
curl -X PATCH http://localhost:<PORT>/consultations/appointments/$APPOINTMENT_ID/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"ANNULE","cancelReason":"test"}'
```

**Example — Add a follow-up note visible to parent (triggers async `FollowUpNoteShared` event):**
```bash
curl -X POST http://localhost:<PORT>/consultations/appointments/$APPOINTMENT_ID/notes \
  -H 'Content-Type: application/json' \
  -d '{"content":"Progrès observés lors de la séance.","visibleToParent":true}'
```

**Example — Get preparation sheet (synchronous OpenFeign call to cours-service):**
```bash
curl http://localhost:<PORT>/consultations/appointments/$APPOINTMENT_ID/preparation
```

### 2.4 ChildController

| Method | Endpoint | Role | Codes |
|--------|----------|------|-------|
| `GET` | `/consultations/children/{childId}/activity-report` | Activity report (calls **game-service** via OpenFeign) | 200 |
| `GET` | `/consultations/children/{childId}/dossier` | Full dossier (calls **cours-service + game-service** via OpenFeign) | 200 |
| `GET` | `/consultations/children/{childId}/recommendation` | Specialist recommendation (calls **cours-service + game-service** via OpenFeign) | 200 |

**Example:**
```bash
curl http://localhost:<PORT>/consultations/children/child123/activity-report
curl http://localhost:<PORT>/consultations/children/child123/dossier
curl http://localhost:<PORT>/consultations/children/child123/recommendation
```


---

## 3. Synchronous Inter-Service Communication (OpenFeign)

The consultation-service acts as both a server and a synchronous client:

| Feign Client | Target Service | Used by |
|--------------|----------------|---------|
| `GameClient` | `game-service` | `ActivityService` (activity report), `DossierService`, `RecommendationService` |
| `CoursClient` | `cours-service` | `PreparationService` (preparation sheet), `DossierService`, `RecommendationService` |

Endpoints on the consultation-service that trigger synchronous OpenFeign calls:
- `GET /consultations/appointments/{id}/preparation` → cours-service
- `GET /consultations/children/{childId}/activity-report` → game-service
- `GET /consultations/children/{childId}/dossier` → cours-service + game-service
- `GET /consultations/children/{childId}/recommendation` → cours-service + game-service

**Feign configuration** (`application.properties`):
```properties
spring.cloud.openfeign.client.config.default.connect-timeout=2000
spring.cloud.openfeign.client.config.default.read-timeout=3000
resilience4j.circuitbreaker.configs.default.failure-rate-threshold=50
resilience4j.timelimiter.configs.default.timeout-duration=4s
```

If the target service is down, Resilience4j circuit breaker opens and calls fail fast instead of blocking indefinitely.

---

## 4. Asynchronous Communication (RabbitMQ)

The consultation-service is a **producer only** — it publishes events to RabbitMQ but does not consume them. The consumer is `schedule-service` (see `endpoint.md` section 8).

Three durable queues are declared in `RabbitConfig`:

| Queue constant | Queue name | Event | Triggered by |
|----------------|------------|-------|--------------|
| `CONFIRMED_QUEUE` | `consultation.confirmed` | `ConsultationConfirmed` | `PATCH /appointments/{id}/status` → status `CONFIRME` |
| `CANCELLED_QUEUE` | `consultation.cancelled` | `ConsultationCancelled` | `PATCH /appointments/{id}/status` → status `ANNULE` |
| `NOTE_SHARED_QUEUE` | `consultation.note-shared` | `FollowUpNoteShared` | `POST /appointments/{id}/notes` when `visibleToParent=true` |

Publisher: `ConsultationEventPublisher`. Each `send(...)` uses `rabbitTemplate.convertAndSend(queue, message)`. If RabbitMQ is down, the appointment/note is still saved and only a log warning is emitted (graceful degradation).

### Sample message payloads

**ConsultationConfirmed:**
```
EVENT=ConsultationConfirmed; appointmentId=<uuid>; parentId=parent456; childId=child123; specialist=Marie Dubois; mode=EN_LIGNE; startAt=2026-12-15T10:00:00
```

**ConsultationCancelled:**
```
EVENT=ConsultationCancelled; appointmentId=<uuid>; parentId=parent456; childId=child123; specialist=Marie Dubois; startAt=2026-12-15T10:00:00; cancelReason=test; lateCancellation=true; slotReleased=true
```

**FollowUpNoteShared:**
```
EVENT=FollowUpNoteShared; noteId=<uuid>; appointmentId=<uuid>; parentId=parent456; childId=child123; authorId=...; preview=Progrès observés lors de la séance...
```

### Testing async

1. Start RabbitMQ: `docker compose -f /home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/RabbitMQ/docker-compose.yml up -d`
2. Trigger an event via the sync endpoints above (e.g., confirm an appointment).
3. Verify the message landed in the queue using the RabbitMQ Management UI (`http://localhost:15672`) or `rabbitmqadmin`:
```bash
rabbitmqadmin get queue=consultation.confirmed requeue=true count=5
rabbitmqadmin get queue=consultation.cancelled requeue=true count=5
rabbitmqadmin get queue=consultation.note-shared requeue=true count=5
```


---

## 5. Testing Guide — curl Examples

Set `PORT` to the random port assigned to the consultation-service (from logs or Eureka).

```bash
PORT=<random-port>

# 1. Health / instance
curl http://localhost:$PORT/consultations/instance

# 2. List specialists
curl http://localhost:$PORT/consultations/specialists

# 3. Book an appointment (capture appointmentId from response)
APPOINTMENT_ID=$(curl -s -X POST http://localhost:$PORT/consultations/appointments \
  -H 'Content-Type: application/json' \
  -d '{"childId":"child123","parentId":"parent456","specialistId":"spec789","startAt":"2026-12-15T10:00:00","mode":"EN_LIGNE"}' | jq -r '.appointmentId')
echo $APPOINTMENT_ID

# 4. Child appointment history
curl "http://localhost:$PORT/consultations/appointments?childId=child123"

# 5. Confirm (triggers async ConsultationConfirmed)
curl -X PATCH http://localhost:$PORT/consultations/appointments/$APPOINTMENT_ID/status \
  -H 'Content-Type: application/json' -d '{"status":"CONFIRME"}'

# 6. Cancel (triggers async ConsultationCancelled)
curl -X PATCH http://localhost:$PORT/consultations/appointments/$APPOINTMENT_ID/status \
  -H 'Content-Type: application/json' -d '{"status":"ANNULE","cancelReason":"test"}'

# 7. Add follow-up note visible to parent (triggers async FollowUpNoteShared)
curl -X POST http://localhost:$PORT/consultations/appointments/$APPOINTMENT_ID/notes \
  -H 'Content-Type: application/json' \
  -d '{"content":"Progrès observés lors de la séance.","visibleToParent":true}'

# 8. Preparation sheet (sync OpenFeign → cours-service)
curl http://localhost:$PORT/consultations/appointments/$APPOINTMENT_ID/preparation

# 9. Activity report (sync OpenFeign → game-service)
curl http://localhost:$PORT/consultations/children/child123/activity-report
```

---

## 6. HTTP Response Codes

| Code | Meaning | Usage in this service |
|------|---------|----------------------|
| 200 | OK | Successful GET/PUT/PATCH |
| 201 | Created | Successful POST (appointment, specialist, availability, note) |
| 204 | No Content | Successful DELETE |
| 400 | Bad Request | Malformed or invalid payload |
| 403 | Forbidden | Insufficient role / not authorized |
| 404 | Not Found | Specialist, appointment, or note not found |
| 409 | Conflict | Time slot already reserved |

---

## Related documents

- [`Backend/endpoint.md`](file:///home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/endpoint.md) — Platform-wide API documentation including inter-service sync (OpenFeign) and async (RabbitMQ) contracts.
- [`Backend/RabbitMQ/README.md`](file:///home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/RabbitMQ/README.md) — RabbitMQ setup and configuration.

