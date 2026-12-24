# Test Scenario — `GET /consultations/children/{childId}/activity-report` → game-service (synchronous OpenFeign)

**Service:** consultation-service  
**Endpoint:** `GET http://localhost:8085/consultations/children/{childId}/activity-report` (via gateway)  
**Inter-service call:** `consultation-service` → `GameClient.getSessions()` → `GET http://localhost:8085/games/sessions` (game-service)  
**Tested via gateway:** `http://localhost:8085` (no direct ports needed)

---

## 1. What this endpoint does

| Layer | File | Behavior |
|-------|------|----------|
| Controller | `ChildController.java:27-30` | `GET /consultations/children/{childId}/activity-report` → `ActivityService.report(childId)` |
| Service | `ActivityService.java:27-68` | 1) Finds the child's most recent `TERMINE` appointment → `endAt` = `since` (or `null` if none). 2) Calls `gameClient.getSessions()` (OpenFeign → game-service `GET /games/sessions`). 3) Filters sessions by `childId` and `playedAt > since`. 4) Computes `averageScore`, `distinctGames`, `trend` (EN_PROGRESSION / EN_BAISSE / STABLE), and `comment`. |
| Feign client | `GameClient.java:14-15` | `@FeignClient(name = "game-service")` → `GET /games/sessions` returns `List<SessionDto>` |
| Response DTO | `ActivityReportResponse.java:5-13` | `(String childId, LocalDateTime since, int sessionsCount, int distinctGames, int averageScore, String trend, String comment)` |

**Key detail:** `ActivityService` calls `gameClient.getSessions()` directly — no circuit breaker (unlike `RecommendationService`). Feign defaults apply: connect timeout 2s, read timeout 3s.

---

## 2. Prerequisites (already verified running)

| Service | Status | Gateway route |
|---------|--------|---------------|
| Eureka Server | UP | `http://localhost:8761` |
| Gateway | UP | `http://localhost:8085` |
| game-service | UP (registered as `GAME-SERVICE`) | `/games/**` → `lb://game-service` |
| consultation-service | UP (registered as `CONSULTATION-SERVICE`) | `/consultations/**` → `lb://consultation-service` |

Both services use `server.port=0` (random port) and are resolved by Eureka name through the gateway. No RabbitMQ needed for this synchronous test.

---

## 3. Step-by-step test scenario

### Step A — Confirm service discovery (sanity check)
```bash
curl -s http://localhost:8761/eureka/apps | grep -E '<name>|<port>' | head -40
```
Expected: both `GAME-SERVICE` and `CONSULTATION-SERVICE` listed.

---

### Step B — Seed game-service with play sessions via gateway

Create sessions for `childId = "child123"`:

```bash
# Session 1 — BEFORE since date (should be excluded)
curl -X POST http://localhost:8085/games/sessions \
  -H 'Content-Type: application/json' \
  -d '{"childId":"child123","score":50,"playedAt":"2026-12-08T14:00:00","gameId":1}'

# Session 2 — BEFORE since date (should be excluded)
curl -X POST http://localhost:8085/games/sessions \
  -H 'Content-Type: application/json' \
  -d '{"childId":"child123","score":70,"playedAt":"2026-12-09T10:00:00","gameId":2}'

# Session 3 — BEFORE since date (should be excluded)
curl -X POST http://localhost:8085/games/sessions \
  -H 'Content-Type: application/json' \
  -d '{"childId":"child123","score":90,"playedAt":"2026-12-09T16:30:00","gameId":1}'

# Session 4 — AFTER since date (should be INCLUDED)
curl -X POST http://localhost:8085/games/sessions \
  -H 'Content-Type: application/json' \
  -d '{"childId":"child123","score":85,"playedAt":"2026-12-12T14:00:00","gameId":2}'
```

Verify:
```bash
curl http://localhost:8085/games/sessions
```
Expected: 7+ sessions total, including ids for `child123`.

---

### Step C — Seed consultation-service with a TERMINÉ appointment (sets `since`)

The appointment status transition is strict: `EN_ATTENTE → CONFIRME → TERMINE`. A past-dated appointment cannot be confirmed.

```bash
# 1. Create appointment with a FUTURE start time
curl -X POST http://localhost:8085/consultations/appointments \
  -H 'Content-Type: application/json' \
  -d '{
    "specialistId": "b03b2932-28c5-4d67-8670-5a66c63a0fe6",
    "parentId": "parent456",
    "childId": "child123",
    "startAt": "2026-12-11T10:00:00",
    "endAt": "2026-12-11T11:00:00",
    "mode": "EN_LIGNE",
    "reason": "test"
  }'
# Response: 201 Created, status EN_ATTENTE, id = <APPOINTMENT_ID>

# 2. EN_ATTENTE -> CONFIRME
curl -X PATCH http://localhost:8085/consultations/appointments/<APPOINTMENT_ID>/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONFIRME"}'

# 3. CONFIRME -> TERMINE
curl -X PATCH http://localhost:8085/consultations/appointments/<APPOINTMENT_ID>/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"TERMINE"}'
```

The `endAt` (`2026-12-11T11:00:00`) becomes the `since` cutoff.

---

### Step D — Call the target endpoint via gateway

```bash
curl -i http://localhost:8085/consultations/children/child123/activity-report
```


---

## 4. Expected successful response (200 OK)

```json
{
  "childId": "child123",
  "since": "2026-12-11T11:00:00",
  "sessionsCount": 1,
  "distinctGames": 1,
  "averageScore": 85,
  "trend": "STABLE",
  "comment": "Les scores sont stables."
}
```

**Computation trace:**
- `since` = `2026-12-11T11:00:00` (from TERMINÉ appointment)
- OpenFeign fetches all sessions from game-service
- Filter by `childId = "child123"` → ids 5, 6, 7, 8
- Filter by `playedAt > since` → only id 8 (`2026-12-12T14:00:00`) survives; ids 5–7 are before `since`
- `sessionsCount` = 1, `distinctGames` = 1, `averageScore` = 85, `trend` = STABLE

---

## 5. Edge cases to test

| # | Scenario | Setup | Expected result |
|---|----------|-------|-----------------|
| 1 | **No completed appointment** | No TERMINE appointment for the child | `since = null`; all sessions for the child count |
| 2 | **No game sessions** | No sessions POSTed for the child | `sessionsCount: 0`, `distinctGames: 0`, `averageScore: 0`, `trend: "AUCUNE_DONNEE"`, comment about encouraging the child |
| 3 | **Sessions all before `since`** | Completed appointment `endAt` after all sessions | Same as #2 (empty report) |
| 4 | **Child with no sessions** | `childId` has appointments but no game sessions | Empty report (`sessionsCount: 0`) |
| 5 | **game-service down** | Stop game-service, call endpoint | Feign read timeout (3s); `ActivityService` has **no circuit breaker** → error response (not graceful) |
| 6 | **Eureka down** | Stop Eureka, call endpoint | Feign cannot resolve `game-service` → error response |

---

## 6. How to verify the synchronous call reached game-service

- **Consultation-service logs:** set `logging.level.com.example.consultation_service.client.GameClient=DEBUG` in `application.properties` to see outbound Feign requests.
- **Game-service logs:** confirm `GET /games/sessions` was handled.
- **Direct cross-check:** `curl http://localhost:8085/games/sessions` to see the raw session list that `consultation-service` filtered.

---

## 7. Quick one-liner (happy path)

```bash
# Seed game-service
curl -X POST http://localhost:8085/games/sessions -H 'Content-Type: application/json' -d '{"childId":"child123","score":85,"playedAt":"2026-12-12T14:00:00","gameId":2}'

# Seed TERMINÉ appointment (EN_ATTENTE → CONFIRME → TERMINE)
# ... via 3 requests above ...

# Call the synchronous inter-service endpoint
curl http://localhost:8085/consultations/children/child123/activity-report
# Expected: 200 with sessionsCount >= 1, since = appointment endAt
```


---

## 8. Actual test result (executed 2026-12-10 via gateway)

All steps were executed successfully against `http://localhost:8085`:

- 3 sessions created for `child123` (ids 5, 6, 7)
- 1 session created after the `since` date (id 8)
- Appointment `f8277f10-3b79-49e5-8c42-7a926b6d4fa3` progressed `EN_ATTENTE → CONFIRME → TERMINE` with `endAt = 2026-12-11T11:00:00`
- Final call `GET /consultations/children/child123/activity-report` returned **200 OK**:
```json
{
  "childId":"child123",
  "since":"2026-12-11T11:00:00",
  "sessionsCount":1,
  "distinctGames":1,
  "averageScore":85,
  "trend":"STABLE",
  "comment":"Les scores sont stables."
}
```

✅ Synchronous OpenFeign inter-service communication `consultation-service → game-service` works end-to-end through the gateway.

