# Video Walkthrough & Feature Reference Guide (5–10 Minutes)

Use this guide when recording your screening explanation video. It explains **every component we built**, **why it is needed in real-world field operations**, and **where to show it** on screen.

---

## Suggested Video Structure (7–8 Minutes Total)

### 1. Problem Understanding & Real-World Context (1 min)
* **Show:** [README.md](README.md) Sections 1 & 2 (Domain + RBAC table).
* **What to say:**
  * Field operations isn't just CRUD—it's two connected lifecycles: **Service Request Management** (intake, triage, SLA assignment) and **Field Maintenance Operations** (work order creation, technician dispatch, execution, and supervisor verification).
  * Explain the 5 roles (`Requester`, `Operations Manager`, `Field Technician`, `Regional Supervisor`, `System Admin`) and why scoping by **Operational Zone** and **Department** matters so a supervisor or planner only acts within their region.

### 2. Why Modular Monolith (`Spring Modulith`) Instead of 6 Microservices (1.5 mins)
* **Show:** [README.md](README.md) Architecture Diagram + `src/main/java/com/copmap/foms/` folder tree + `ModularityTests.java`.
* **What to say:**
  * Instead of spinning up 6 separate Spring Boot apps (which complicates local setup and adds network hops), we built a **Modular Monolith** with 6 strict bounded contexts: `iam`, `requests`, `operations`, `notifications`, `audit`, and `documents`.
  * Modules **never** import each other's repositories. They communicate only through **public Port interfaces** (`UserLookupPort`, `ServiceRequestPort`, `WorkOrderPort`) and **Domain Events** (`WorkOrderAssignedEvent`, `WorkOrderStatusChangedEvent`, `SlaBreachDetectedEvent`).
  * Point out `ModularityTests.java` (`ApplicationModules.verify()`)—it automatically fails the build if any developer accidentally breaks module boundaries. Each module can be extracted into a standalone microservice later with minimal refactoring.

### 3. Database Design & Flyway Migrations (1 min)
* **Show:** [README.md](README.md) ERD + `src/main/resources/db/migration/V1__init_schema.sql`.
* **What to say:**
  * Walk through the **8 tables**: `teams_departments`, `service_zones`, `users`, `service_requests`, `work_orders`, `technician_assignments`, `status_updates_activity_logs`, and `alerts_events`.
  * Highlight two senior engineering choices:
    1. **Optimistic Locking (`version` column on `work_orders`)** so concurrent edits never overwrite each other silently.
    2. **Append-only `status_updates_activity_logs`** populated asynchronously via `@TransactionalEventListener(AFTER_COMMIT)` so audit trails are decoupled from the main transaction.

### 4. Meaningful Redis Usage (1.5 mins)
* **Show:** `RedisDistributedLock.java`, `RedisIdempotencyService.java`, `WorkOrderService.java`, and `SlaEscalationScheduler.java`.
* **What to say (Why each Redis pattern is needed in field ops):**
  1. **Distributed Lock (`SET lock:tech:{id} NX EX 10` + Lua release):** Prevents two planners from double-booking the same technician at the exact same second.
  2. **Idempotency Keys (`Idempotency-Key` header):** Field technicians work in basements or rural areas with unstable mobile networks. If their app retries a "Complete Task" request, Redis returns the cached response without duplicating work or audit logs.
  3. **Zone Technician Availability Cache (`Hash`):** Fast lookup of `AVAILABLE` vs `BUSY` technicians per zone.
  4. **SLA Escalation Queue (`ZSET` + `@Scheduled` `SlaEscalationScheduler`):** Stores `slaDueAt` epoch timestamps; overdue work orders trigger `SlaBreachDetectedEvent` (`CRITICAL` alert).
  5. **Pub/Sub + SSE (`OperationsStreamController`):** Pushes real-time status changes and SLA alerts to the Operations Dashboard without polling.

### 5. Live Demo: Docker + Postman End-to-End Flow + PDF Report (2–3 mins)
* **Show:** Terminal running `docker compose up --build`, then Postman running `postman/FOMS.postman_collection.json` steps **1 → 13**:
  1. `Requester` logs in → creates Service Request (`SUBMITTED`).
  2. `Operations Manager` logs in → triages & approves (`APPROVED`, sets SLA).
  3. `Operations Manager` creates Work Order (`CREATED`) → assigns `Field Technician` (`ASSIGNED`, acquires & releases Redis lock).
  4. `Field Technician` logs in → starts Work Order (`IN_PROGRESS`) → completes with `Idempotency-Key` (`PENDING_VERIFICATION`).
  5. `Regional Supervisor` logs in → verifies & closes (`VERIFIED_CLOSED`) → views immutable **Audit Trail** (step 12) → downloads the generated **PDF Work Order Report** (step 13).
  6. Show the `409 Conflict` RFC 7807 `ProblemDetail` response if someone tries an illegal state transition (e.g., jumping straight from `CREATED` to `VERIFIED_CLOSED`).
