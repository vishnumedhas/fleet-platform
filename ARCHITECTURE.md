# Architecture

## Overview
Devices send batched events over HTTP. The API stores them durably in MySQL
(a transactional inbox), a worker pool processes them, rules open incidents,
and an outbox delivers notifications. The dashboard reads REST snapshots and
live updates.

```mermaid
flowchart LR
  D["Devices / Simulator"] -->|"POST /api/events + X-API-Key"| API["Ingestion API"]
  API -->|"INSERT PENDING, unique device_id + event_id"| DB[("MySQL")]
  W["Worker: SKIP LOCKED + lease"] -->|"claim PENDING"| DB
  W --> R["Rules engine"]
  R -->|"incident + outbox row, same tx"| DB
  H["Heartbeat checker"] --> DB
  N["Notification sender"] -->|"poll outbox, backoff"| WH["Webhook"]
  DB --> UI["React dashboard"]
```

## Components
- **Ingestion**: authenticates by hashed API key, validates each event separately,
  stores valid ones as PENDING, reports ACCEPTED / DUPLICATE / INVALID per event.
  Returns 429 with Retry-After when the PENDING backlog exceeds a limit.
- **Worker**: claims rows with `SELECT ... FOR UPDATE SKIP LOCKED`, sets a 30 s lease,
  processes each event in its own transaction. Failures increment `attempts`;
  after 5 the event becomes DEAD. Expired leases are returned to PENDING.
- **Rules engine**: THRESHOLD and EVENT_TYPE rules. Every decision is written to
  `rule_evaluations`, so "why was / wasn't an incident created" is answerable.
- **Incident dedupe**: one open incident per rule and device, enforced by the
  unique key `(dedupe_key, open_flag)`. `open_flag` is 1 while open and NULL once
  resolved, so history is kept and a new incident can open later.
- **Heartbeat checker**: opens an incident when a device is silent longer than the
  rule's duration, and auto-resolves it when the device reports again.
- **Outbox**: the notification row is inserted in the same transaction as the incident.
  The sender retries with exponential backoff (5, 10, 20, 40 s) and marks FAILED
  after 5 attempts.

## Delivery guarantees
- Ingestion is idempotent: the same `(device_id, event_id)` is stored once.
- Processing is at-least-once (a crash can reprocess an event).
- Together this gives effectively-once outcomes per event: reprocessing cannot create
  a second incident, because dedupe is enforced by the database.
- "ACCEPTED" means durably stored.
- Notifications are at-least-once. A crash between send and commit can cause a duplicate.

## Handling the required scenarios
| Scenario | Behaviour |
|---|---|
| Duplicate events | Unique key; reported as DUPLICATE |
| Malformed events | Rejected individually; the rest of the batch passes |
| Out-of-order / replayed after reconnect | Both `event_time` and `received_at` stored; `last_seen_at` uses server time, so a replay burst means "device is back" |
| Burst beyond capacity | 429 + Retry-After; the device keeps its offline buffer |
| Worker crash | Lease expires; event returns to PENDING |
| Poison event | After 5 attempts it becomes DEAD, with `last_error` |
| Notification service down | Outbox retries with backoff; FAILED is visible |
| Two workers race on one incident | Unique key rejects the second insert; the event is retried and updates the existing incident |
| Device silent | Heartbeat incident, auto-resolved on return |

## Alternatives considered
- **Kafka / RabbitMQ**: better throughput and fan-out, but extra infrastructure and
  operational cost. MySQL already gives durability and transactions, which keeps
  the incident and its notification atomic. Adopt a broker when ingestion outgrows
  one database or several consumers need the stream.
- **Redis**: fast, but adds a second store to keep consistent for no gain at this scale.
- **Microservices**: unnecessary complexity for one team and one deployable.

## Known limitations
- A single MySQL instance is the bottleneck and a single point of failure.
- Polling adds up to about 1 s of processing latency.
- Threshold rules fire on single events (no "N times in M minutes" windows).
- API keys are per device with no rotation; operator endpoints have no authentication.
- The dashboard refreshes by polling, so updates can lag by a few seconds.
- Event payloads are stored as JSON text, with no schema registry.

## Deployment notes
- Containerise the backend and frontend; run several stateless backend replicas
  (safe because of SKIP LOCKED and the unique keys).
- Managed MySQL with a read replica for dashboard queries; archive or partition `events` by date.
- Switch the DB queue for Kafka at high volume, keeping the outbox pattern.
- Prometheus + Grafana, alerting on backlog size, DEAD events, and FAILED notifications.
- Replace the mock webhook with a real provider (email, Slack, SMS).
- Use Actuator liveness and readiness probes for orchestration.
- Move secrets out of `application.yml`; add TLS and per-operator auth.