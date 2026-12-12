# Field Operations Management System (FOMS)

> Backend Engineering Screening Task — **Modular Monolith (Spring Modulith)** architecture with Event-Driven Domain Boundaries, PostgreSQL, and Redis.

---

## 1. Research & Domain Understanding

Field Operations Management bridges **what needs to be fixed** (Service Request Management) with **who fixes it on the ground and how it is verified** (Field Maintenance Operations).

### Core Concepts
* **Service Request Management (Intake & Triage):** The front-door workflow where issues (equipment failure, infrastructure damage, scheduled maintenance, or customer complaints) are reported, geo-tagged to an operational zone, categorized, assigned a priority/SLA, and either approved for field action or rejected/merged.
* **Field Maintenance Operations (Dispatch, Execution & Closure):** The execution workflow where an approved request becomes one or more actionable **Work Orders**. Operations planners dispatch qualified technicians, track travel/on-site progress, handle delays or escalations, and require supervisory verification before closing the job.
* **How Technicians & Resources Are Assigned:** In real-world operations, dispatch is constrained by four factors:
  1. **Operational Zone / Location** (minimizing travel time),
  2. **Department / Skill Match** (electrical, plumbing, network, HVAC),
  3. **Real-Time Availability** (shift status, active workload cap), and
  4. **SLA Priority** (critical/emergency requests preempt routine maintenance).
* **Operational Ownership:**
  * **Creates requests:** Customers, citizens, automated sensors, or internal inspectors (`Requester`).
  * **Plans & dispatches:** Operations Managers / Dispatch Planners.
  * **Executes in the field:** Field Technicians / Service Engineers.
  * **Monitors, escalates & verifies:** Regional Supervisors & Administrators.

---

## 2. Actor & Role Design (RBAC)

### Authentication & Scoping Assumptions
* **Stateless JWT Authentication** (`Authorization: Bearer <token>`) issued by the IAM module.
* Every token carries `userId`, `role`, `departmentId`, and `assignedZoneIds[]` so authorization is enforced at both the **endpoint level** (`@PreAuthorize`) and **data-scope level** (e.g., a Regional Supervisor only sees/verifies zones they own).
* **Multi-tenancy note:** Designed as **Zone & Department-scoped** for a single organization; adding a `tenant_id` discriminator column + PostgreSQL Row-Level Security (RLS) extends this to multi-tenant SaaS with minimal schema change.

### Role-Based Access Matrix

| Capability | Requester / Operator | Operations Manager (Planner) | Field Technician | Regional Supervisor | System Admin |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Create Service Request | ✅ | ✅ | ✅ (field-spotted) | ✅ | ✅ |
| Triage / Approve / Reject Request | ❌ | ✅ | ❌ | ✅ | ✅ |
| Create & Schedule Work Order | ❌ | ✅ | ❌ | ✅ | ✅ |
| Assign / Reassign Technician | ❌ | ✅ (in scope) | ❌ | ✅ (override) | ✅ |
| Accept / Start / Complete Work Order | ❌ | ❌ | ✅ (assigned only) | ❌ | ❌ |
| Verify & Close Work Order | ❌ | ✅ (routine) | ❌ | ✅ (all/escalated) | ✅ |
| View Live Dashboard & SLA Alerts | ❌ | ✅ (dept/zone) | ❌ (own tasks) | ✅ (region) | ✅ (global) |
| Manage Users, Zones & Teams | ❌ | ❌ | ❌ | ✅ (zone teams) | ✅ |

---

## 3. System Architecture & Service Boundaries

### Architectural Choice: Modular Monolith (Spring Modulith) → Microservices Path
Instead of prematurely splitting into 6 separate deployables (which adds network latency and operational overhead), the backend is built as a **Modular Monolith** using **Spring Modulith** principles:
* Each domain lives in its own isolated package (`iam`, `requests`, `operations`, `notifications`, `audit`, `documents`) with **strict module boundaries** verified by automated architecture tests.
* Modules **never** query another module's repositories directly. They communicate via:
  1. **Public Module APIs** (explicit interfaces for synchronous lookups), and
  2. **Asynchronous Domain Events** (e.g., `WorkOrderAssignedEvent`, `WorkOrderStatusChangedEvent`, `SlaBreachDetectedEvent`).
* Each module maps **1:1 to a future microservice** when independent scaling is needed.

### High-Level Architecture

```mermaid
flowchart LR
    subgraph Clients
        Web["Operations Dashboard (Web)"]
        Mob["Field Technician App (Mobile)"]
    end

    Web -->|REST / SSE| GW["API Gateway / Spring Boot App"]
    Mob -->|REST + Idempotency-Key| GW

    subgraph ModularMonolith["Spring Modulith Backend"]
        IAM["IAM & Zones Module"]
        REQ["Service Requests Module"]
        OPS["Work Orders & Dispatch Module"]
        NOTIF["Alerts & Notifications Module"]
        AUDIT["Audit & Activity Log Module"]
        PDF["Documents / PDF Module"]

        REQ -->|ServiceRequestPort| OPS
        OPS -->|Domain Event| NOTIF
        OPS -->|Domain Event| AUDIT
        REQ -->|Domain Event| AUDIT
        OPS -->|WorkOrderPort| PDF
    end

    GW --> IAM
    GW --> REQ
    GW --> OPS
    GW --> PDF

    ModularMonolith --> PG[("PostgreSQL (Primary DB)")]
    ModularMonolith --> RD[("Redis (Locks, Cache, Pub/Sub, SLA ZSET)")]
    NOTIF --> Ext["Email / FCM / Mock WhatsApp"]
    PDF --> Obj["Object Storage (S3/MinIO)"]
```

### Microservice Boundaries (Target State)
1. **IAM & Topology Service:** Users, roles, departments, operational zones.
2. **Service Request Service:** Intake, deduplication, triage, SLA calculation.
3. **Field Operations & Dispatch Service:** Work order lifecycle, state machine, technician assignment.
4. **Notification & Escalation Service:** SLA monitoring, delay alerts, multi-channel delivery.
5. **Audit & Compliance Service:** Append-only activity log for every state transition.
6. **Document Service:** Async PDF generation for Work Orders, Inspection Checklists, and Completion Reports.

### Redis Usage (Where & Why)
1. **Distributed Locking (`SET lock:technician:{id} <reqId> NX EX 10`):** Prevents race conditions where two planners simultaneously assign the same technician (or claim the same work order).
2. **Idempotency Keys (`idem:{userId}:{key}` with 24h TTL):** Field technicians often operate in low-connectivity zones and retry requests. Caching the response for `Idempotency-Key` prevents duplicate work orders or duplicate status transitions.
3. **Technician Availability Cache (`Hash` / `Set` by `zone_id`):** Fast O(1)/O(N) lookup of `AVAILABLE` technicians in a zone without hitting PostgreSQL on every dispatch screen refresh.
4. **SLA Escalation Queue (`ZSET` scored by `slaDueAt` epoch) & Pub/Sub:** Tracks upcoming SLA breaches and broadcasts real-time events (`ops:events:{zoneId}`) to connected dashboard clients.

### Real-Time Mechanism
* **Server-Sent Events (SSE)** (`GET /api/v1/stream/operations?zoneId=...`) backed by **Redis Pub/Sub** for the Operations Dashboard.
* *Why SSE over Polling or WebSockets?* Operations dashboards primarily receive server-pushed updates (status changes, delay alerts, escalations). SSE works over standard HTTP/2, auto-reconnects natively in browsers, and avoids WebSocket statefulness overhead. (WebSockets can be added specifically for high-frequency technician GPS streaming).

---

## 4. Operational Workflows & State Machines

### Service Request Lifecycle

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED: Requester submits issue
    SUBMITTED --> TRIAGED: Planner sets priority and SLA
    TRIAGED --> APPROVED: Validated for field action
    TRIAGED --> REJECTED: Duplicate or invalid
    APPROVED --> IN_EXECUTION: Work Orders created
    IN_EXECUTION --> RESOLVED: All linked Work Orders verified
    RESOLVED --> CLOSED: Requester or system closes
    REJECTED --> [*]
    CLOSED --> [*]
```

### Work Order Lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED: Generated from Approved Request
    CREATED --> ASSIGNED: Technician locked and assigned
    ASSIGNED --> IN_PROGRESS: Technician checks in on site
    ASSIGNED --> CREATED: Technician rejected or reassigned
    IN_PROGRESS --> PENDING_VERIFICATION: Technician submits completion notes
    IN_PROGRESS --> ON_HOLD: Blocked by parts or weather
    ON_HOLD --> IN_PROGRESS: Blocker cleared
    PENDING_VERIFICATION --> VERIFIED_CLOSED: Supervisor approves
    PENDING_VERIFICATION --> REOPENED: Failed inspection
    REOPENED --> IN_PROGRESS: Technician re-dispatched
    VERIFIED_CLOSED --> [*]
```

### End-to-End Dispatch & Completion Sequence

```mermaid
sequenceDiagram
    actor Planner
    participant API as Operations API
    participant Redis
    participant DB as PostgreSQL
    participant Events as Domain Event Bus
    actor Tech as Field Technician

    Planner->>API: POST /work-orders/{id}/assign (technicianId)
    API->>Redis: SET lock:tech:{id} NX EX 10
    alt Lock acquired
        API->>DB: Verify WO state=CREATED & Tech active in zone
        API->>DB: Save TechnicianAssignment & update WO=ASSIGNED
        API->>Redis: Update Tech availability cache -> BUSY
        API->>Events: Publish WorkOrderAssignedEvent
        Events-->>API: Async: AuditLog + Push Notification + SSE Alert
        API->>Redis: DEL lock:tech:{id}
        API-->>Planner: 200 OK (WorkOrderResponse)
    else Lock busy
        API-->>Planner: 409 Conflict (Technician currently being assigned)
    end

    Tech->>API: PATCH /work-orders/{id}/status (IN_PROGRESS -> PENDING_VERIFICATION)
    Note over Tech,API: Header: Idempotency-Key: uuid-123
    API->>Redis: Check idem:tech:{uuid-123}
    API->>DB: Validate state transition & persist
    API->>Events: Publish WorkOrderCompletedEvent
    Events-->>API: Async: AuditLog + Notify Supervisor
    API-->>Tech: 200 OK
```

---

## 5. Data Design

### Entity-Relationship Diagram (8 Core Entities)

```mermaid
erDiagram
    SERVICE_ZONES ||--o{ USERS : "operates in"
    SERVICE_ZONES ||--o{ SERVICE_REQUESTS : "located in"
    TEAMS_DEPARTMENTS ||--o{ USERS : "belongs to"
    TEAMS_DEPARTMENTS ||--o{ SERVICE_REQUESTS : "routed to"

    USERS ||--o{ SERVICE_REQUESTS : "creates or triages"
    SERVICE_REQUESTS ||--o{ WORK_ORDERS : "spawns"

    WORK_ORDERS ||--o{ TECHNICIAN_ASSIGNMENTS : "assigned via"
    USERS ||--o{ TECHNICIAN_ASSIGNMENTS : "assigned as technician"

    WORK_ORDERS ||--o{ STATUS_UPDATES_AUDIT_LOGS : "records history"
    SERVICE_REQUESTS ||--o{ STATUS_UPDATES_AUDIT_LOGS : "records history"
    WORK_ORDERS ||--o{ ALERTS_EVENTS : "triggers"

    USERS {
        uuid id PK
        string email "unique"
        string full_name
        string role
        uuid department_id FK
        uuid primary_zone_id FK
        boolean active
    }
    TEAMS_DEPARTMENTS {
        uuid id PK
        string name "unique"
        string code
    }
    SERVICE_ZONES {
        uuid id PK
        string name
        string region_code "unique"
        decimal center_lat
        decimal center_lng
    }
    SERVICE_REQUESTS {
        uuid id PK
        string request_number "unique"
        string title
        string description
        string priority
        string status
        uuid zone_id FK
        uuid department_id FK
        uuid created_by FK
        timestamp sla_due_at
    }
    WORK_ORDERS {
        uuid id PK
        string work_order_number "unique"
        uuid service_request_id FK
        uuid zone_id FK
        string status
        jsonb checklist
        timestamp scheduled_start
        timestamp completed_at
        bigint version
    }
    TECHNICIAN_ASSIGNMENTS {
        uuid id PK
        uuid work_order_id FK
        uuid technician_id FK
        uuid assigned_by FK
        string assignment_status
        timestamp assigned_at
        timestamp unassigned_at
    }
    STATUS_UPDATES_AUDIT_LOGS {
        uuid id PK
        string entity_type
        uuid entity_id
        string previous_status
        string new_status
        uuid actor_id FK
        jsonb metadata
        timestamp created_at
    }
    ALERTS_EVENTS {
        uuid id PK
        uuid work_order_id FK
        string alert_type
        string severity
        string status
        string message
        timestamp triggered_at
    }
```

### Key Data Modeling Decisions
* **Optimistic Locking (`version` on `work_orders`):** Prevents lost updates when a supervisor cancels or updates priority while a technician submits a status change.
* **`JSONB` for `checklist` & `metadata`:** Field inspections vary by department (electrical vs. plumbing); `JSONB` avoids rigid EAV tables while keeping core relational integrity.
* **Append-only `status_updates_activity_logs`:** Never updated or deleted—provides a compliance-grade audit trail.

---

## 6. API Contracts (Frontend-First Design)

All endpoints return consistent JSON envelopes and **RFC 7807 `ProblemDetail`** errors (including `currentState` and `allowedTransitions` on `409 Conflict` so the frontend can immediately sync UI state).

| Method | Endpoint | Role(s) | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/token` | Public | Obtain JWT for testing/demo roles |
| `POST` | `/api/v1/service-requests` | Requester, Planner | Create a new service request |
| `GET` | `/api/v1/service-requests?zoneId=&status=&page=&size=` | Planner, Supervisor | Paginated & filtered request queue |
| `PATCH` | `/api/v1/service-requests/{id}/triage` | Planner, Supervisor | Set priority/SLA & approve/reject |
| `POST` | `/api/v1/work-orders` | Planner, Supervisor | Convert approved request into Work Order |
| `POST` | `/api/v1/work-orders/{id}/assign` | Planner, Supervisor | Assign technician (uses Redis distributed lock) |
| `PATCH` | `/api/v1/work-orders/{id}/status` | Technician, Supervisor | Transition state (`Idempotency-Key` supported) |
| `GET` | `/api/v1/audit-trail/{entityType}/{entityId}` | Planner, Supervisor | Chronological status & activity history (`WORK_ORDER` / `SERVICE_REQUEST`) |
| `GET` | `/api/v1/stream/operations?zoneId=` | Planner, Supervisor | Live SSE stream for status & SLA alerts |
| `GET` | `/api/v1/work-orders/{id}/report` | Planner, Supervisor | Download generated Work Order PDF report (`application/pdf`) |

---

## 7. Implementation Scope: Implemented vs. Skipped

| Component | Status | Notes |
| :--- | :---: | :--- |
| **System Architecture, RBAC, ERD & Diagrams** | ✅ Implemented | Full coverage in this README |
| **Spring Modulith Core (`iam`, `requests`, `operations`, `audit`, `notifications`, `documents`)** | ✅ Implemented | Clean end-to-end flow with `ModularityTests` boundary verification |
| **PostgreSQL + Flyway Migrations** | ✅ Implemented | Full 8-table schema (`V1__init_schema.sql`) + seeded demo users/zones (`V2__seed_demo_data.sql`) |
| **Redis (Distributed Lock, Idempotency, Availability, SLA ZSET, Pub/Sub)** | ✅ Implemented | Real operational usage, including scheduled SLA breach escalation |
| **SSE Live Operations Stream** | ✅ Implemented | Real-time status & alert push (`GET /api/v1/stream/operations`) |
| **PDF Report Generation** | ✅ Implemented | OpenPDF report endpoint (`GET /api/v1/work-orders/{id}/report`) |
| **Automated Tests** | ✅ Implemented | `ModularityTests`, `WorkOrderStateMachineTest`, `EndToEndFlowIntegrationTest` |
| **Docker & `docker-compose.yml`** | ✅ Implemented | One-command startup (`App + Postgres + Redis`) |
| **Postman Collection** | ✅ Implemented | `postman/FOMS.postman_collection.json` with automated variable chaining |
| **External WhatsApp / FCM Gateways** | ⏭️ Skipped | Simulated via structured async `[MOCK-WHATSAPP/FCM]` notification log channel |

---

## 8. Trade-Offs

1. **Modular Monolith vs. Separate Microservices:** Chose Spring Modulith so the reviewer can run the entire system with one `docker compose up` while still enforcing strict service boundaries and event-driven communication.
2. **SSE vs. WebSockets:** Chose SSE for the operations dashboard because updates are server-to-client; avoids sticky sessions and WebSocket broker complexity.
3. **Shared DB + Zone Scoping vs. Multi-DB Tenancy:** Keeps queries and migrations simple while cleanly supporting regional isolation; can evolve to `tenant_id` + RLS if sold as multi-tenant SaaS.

---

## 9. Running with Docker & Testing

### Start the Full Stack (App + PostgreSQL + Redis)
```bash
docker compose up --build
```
The API will be available at `http://localhost:8080` (health check: `GET /actuator/health`). Flyway automatically creates all 8 tables and seeds demo users, departments, and operational zones on startup.

### Run Tests Locally (Maven + H2)
```bash
mvn test -Dspring.profiles.active=test
```

### Import Postman Collection
Import `postman/FOMS.postman_collection.json` into Postman and run requests `1` through `12` in order—JWT tokens, `service_request_id`, and `work_order_id` are automatically captured in collection variables.
