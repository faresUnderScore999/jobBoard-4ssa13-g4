# Test Scenario — Asynchronous Communication via RabbitMQ (consultation-service → RabbitMQ)

**Service:** consultation-service  
**Broker:** RabbitMQ at `localhost:5672` (guest/guest), Management UI at `http://localhost:15672`  
**Gateway:** `http://localhost:8085`  
**Pattern:** Producer-only — consultation-service publishes events but does not consume them.  
**Consumer:** schedule-service (per `endpoint.md` section 8)

---

## 1. Async Events Overview

| Queue | Event | Triggered by | Publishing class |
|-------|-------|--------------|------------------|
| `consultation.confirmed` | `ConsultationConfirmed` | `PATCH /appointments/{id}/status` → `CONFIRME` | `ConsultationEventPublisher.publishConfirmed()` |
| `consultation.cancelled` | `ConsultationCancelled` | `PATCH /appointments/{id}/status` → `ANNULE` | `ConsultationEventPublisher.publishCancelled()` |
| `consultation.note-shared` | `FollowUpNoteShared` | `POST /appointments/{id}/notes` when `visibleToParent=true` | `ConsultationEventPublisher.publishNoteShared()` |

Publisher: `ConsultationEventPublisher` — uses `rabbitTemplate.convertAndSend(queue, message)`.  
If RabbitMQ is down, the appointment/note is still saved and only a log warning is emitted (graceful degradation).

**Message format (plain text):**
```
EVENT=ConsultationConfirmed; appointmentId=<uuid>; parentId=...; childId=...; specialist=...; mode=...; startAt=...
EVENT=ConsultationCancelled; appointmentId=<uuid>; parentId=...; childId=...; specialist=...; startAt=...; cancelReason=...; lateCancellation=...; slotReleased=true
EVENT=FollowUpNoteShared; noteId=<uuid>; appointmentId=<uuid>; parentId=...; childId=...; authorId=...; preview=...
```

---

## 2. Prerequisites (verified running)

| Component | Status |
|-----------|--------|
| RabbitMQ (container `rabbitmq:3-management`) | UP, healthy |
| AMQP port 5672 | LISTENING |
| Management UI port 15672 | LISTENING (guest/guest) |
| Gateway `http://localhost:8085` | UP |
| consultation-service | UP (registered in Eureka) |
| game-service | UP (registered in Eureka) |

---

## 3. Step-by-step test scenario

### Step A — Confirm RabbitMQ queues exist (declared by RabbitConfig on startup)
```bash
curl -s -u guest:guest http://localhost:15672/api/queues | python3 -c "
import sys,json
for q in json.load(sys.stdin):
    if q['name'].startswith('consultation'):
        print(f\"{q['name']}: {q['messages']} messages\")
"
```
Expected: `consultation.confirmed`, `consultation.cancelled`, `consultation.note-shared` all exist (durable, 0 consumers).

---

### Step B — Event 1: ConsultationConfirmed

Create an appointment and confirm it:

```bash
SPECIALIST_ID="b03b2932-28c5-4d67-8670-5a66c63a0fe6"

# 1. Create appointment (EN_ATTENTE)
curl -X POST http://localhost:8085/consultations/appointments \
  -H 'Content-Type: application/json' \
  -d '{
    "specialistId": "'"$SPECIALIST_ID"'",
    "parentId": "parent456",
    "childId": "child123",
    "startAt": "2026-12-13T10:00:00",
    "endAt": "2026-12-13T11:00:00",
    "mode": "EN_LIGNE",
    "reason": "test async confirmed"
  }'

# 2. Confirm → triggers ConsultationConfirmed
APPT_ID=<id-from-step-1>
curl -X PATCH http://localhost:8085/consultations/appointments/$APPT_ID/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONFIRME"}'
```

**Expected queue message** in `consultation.confirmed`:
```
EVENT=ConsultationConfirmed; appointmentId=<uuid>; parentId=parent456; childId=child123; specialist=Sana Ben Salah; mode=EN_LIGNE; startAt=2026-12-13T10:00
```

---

### Step C — Event 2: ConsultationCancelled

Cancel the same appointment (CONFIRME → ANNULE):

```bash
curl -X PATCH http://localhost:8085/consultations/appointments/$APPT_ID/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"ANNULE","cancelReason":"test async cancel"}'
```

**Expected queue message** in `consultation.cancelled`:
```
EVENT=ConsultationCancelled; appointmentId=<uuid>; parentId=parent456; childId=child123; specialist=Sana Ben Salah; startAt=2026-12-13T10:00; cancelReason=test async cancel; lateCancellation=false; slotReleased=true
```

> Status transition rule: `EN_ATTENTE → CONFIRME → ANNULE`. You cannot go directly `EN_ATTENTE → TERMINE` (409 Conflict).

---

### Step D — Event 3: FollowUpNoteShared

Create a new appointment, confirm it, then add a note visible to parent:

```bash
# 1. Create + confirm appointment
curl -X POST http://localhost:8085/consultations/appointments \
  -H 'Content-Type: application/json' \
  -d '{
    "specialistId": "'"$SPECIALIST_ID"'",
    "parentId": "parent456",
    "childId": "child123",
    "startAt": "2026-12-14T10:00:00",
    "endAt": "2026-12-14T11:00:00",
    "mode": "PRESENTIEL",
    "reason": "test note shared"
  }'
APPT_ID2=<id-from-response>
curl -X PATCH http://localhost:8085/consultations/appointments/$APPT_ID2/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONFIRME"}'

# 2. Add note with visibleToParent=true → triggers FollowUpNoteShared
curl -X POST http://localhost:8085/consultations/appointments/$APPT_ID2/notes \
  -H 'Content-Type: application/json' \
  -d '{"content":"Progrès observés lors de la séance.","visibleToParent":true}'
```

**Expected queue message** in `consultation.note-shared`:
```
EVENT=FollowUpNoteShared; noteId=<uuid>; appointmentId=<uuid>; parentId=parent456; childId=child123; authorId=null; preview=Progrès observés lors de la séance...
```

> Note: `visibleToParent` MUST be `true` in the JSON body. If omitted or `false`, no event is published (the note is still saved).

---

### Step E — Verify all messages in RabbitMQ

```bash
# Check queue counts
curl -s -u guest:guest http://localhost:15672/api/queues | python3 -c "
import sys,json
for q in json.load(sys.stdin):
    if q['name'].startswith('consultation'):
        print(f\"{q['name']}: {q['messages']} messages\")
"

# Peek at messages (non-destructive, requeues)
curl -s -u guest:guest http://localhost:15672/api/queues/%2F/consultation.confirmed/get -X POST \
  -H 'Content-Type: application/json' \
  -d '{"count":5,"requeue":true,"encoding":"auto","ackmode":"ack_requeue_true","truncate":"5000"}'

curl -s -u guest:guest http://localhost:15672/api/queues/%2F/consultation.cancelled/get -X POST \
  -H 'Content-Type: application/json' \
  -d '{"count":5,"requeue":true,"encoding":"auto","ackmode":"ack_requeue_true","truncate":"5000"}'

curl -s -u guest:guest http://localhost:15672/api/queues/%2F/consultation.note-shared/get -X POST \
  -H 'Content-Type: application/json' \
  -d '{"count":5,"requeue":true,"encoding":"auto","ackmode":"ack_requeue_true","truncate":"5000"}'
```


---

## 4. Actual test result (executed 2026-12-10 via gateway)

All three async events were triggered and verified:

### Appointment A (`efff336e-469d-4783-a611-f838cf0e2f30`)
- Created → `EN_ATTENTE`
- Confirmed → `CONFIRME` → published `ConsultationConfirmed`
- Cancelled → `ANNULE` → published `ConsultationCancelled`

### Appointment B (`3e68966b-08be-4c43-b987-0aabaa9145ba`)
- Created → `EN_ATTENTE`
- Confirmed → `CONFIRME` → published `ConsultationConfirmed`
- Note added with `visibleToParent=true` → published `FollowUpNoteShared`

### Final queue state
| Queue | Messages | Sample payload |
|-------|----------|----------------|
| `consultation.confirmed` | 3 | `EVENT=ConsultationConfirmed; appointmentId=f8277f10-...; parentId=parent456; childId=child123; specialist=Sana Ben Salah; mode=EN_LIGNE; startAt=2026-12-11T10:00` |
| `consultation.cancelled` | 1 | `EVENT=ConsultationCancelled; appointmentId=efff336e-...; parentId=parent456; childId=child123; specialist=Sana Ben Salah; startAt=2026-12-13T10:00; cancelReason=test async cancel; lateCancellation=false; slotReleased=true` |
| `consultation.note-shared` | 1 | `EVENT=FollowUpNoteShared; noteId=6debce3f-...; appointmentId=3e68966b-...; parentId=parent456; childId=child123; authorId=null; preview=Progrès observés lors de la séance async test.` |

✅ All three asynchronous RabbitMQ events work end-to-end through the gateway.

---

## 5. Edge cases

| # | Scenario | Expected |
|---|----------|----------|
| 1 | **RabbitMQ down** | HTTP calls still succeed (200/201); appointment/note saved; only log warning emitted (graceful degradation) |
| 2 | **Note with visibleToParent=false** | Note saved (201) but NO `FollowUpNoteShared` event published |
| 3 | **Direct EN_ATTENTE → TERMINE** | 409 Conflict (transition not allowed); no event |
| 4 | **Confirm past-dated appointment** | 409 Conflict ("Impossible de confirmer un rendez-vous déjà passé"); no event |

