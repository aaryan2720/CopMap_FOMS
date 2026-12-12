-- 1. Teams / Departments
CREATE TABLE teams_departments (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    code VARCHAR(32) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Service Locations / Operational Zones
CREATE TABLE service_zones (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    region_code VARCHAR(32) NOT NULL UNIQUE,
    center_lat DECIMAL(9, 6),
    center_lng DECIMAL(9, 6),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Users
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(40) NOT NULL,
    department_id UUID REFERENCES teams_departments(id),
    primary_zone_id UUID REFERENCES service_zones(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Service Requests
CREATE TABLE service_requests (
    id UUID PRIMARY KEY,
    request_number VARCHAR(40) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    priority VARCHAR(24) NOT NULL,
    status VARCHAR(32) NOT NULL,
    zone_id UUID NOT NULL REFERENCES service_zones(id),
    department_id UUID NOT NULL REFERENCES teams_departments(id),
    created_by UUID NOT NULL REFERENCES users(id),
    triaged_by UUID REFERENCES users(id),
    sla_due_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_sr_zone_status ON service_requests(zone_id, status);

-- 5. Work Orders
CREATE TABLE work_orders (
    id UUID PRIMARY KEY,
    work_order_number VARCHAR(40) NOT NULL UNIQUE,
    service_request_id UUID NOT NULL REFERENCES service_requests(id),
    zone_id UUID NOT NULL REFERENCES service_zones(id),
    status VARCHAR(32) NOT NULL,
    checklist TEXT,
    completion_notes TEXT,
    scheduled_start TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_wo_zone_status ON work_orders(zone_id, status);
CREATE INDEX idx_wo_request_id ON work_orders(service_request_id);

-- 6. Technician Assignments
CREATE TABLE technician_assignments (
    id UUID PRIMARY KEY,
    work_order_id UUID NOT NULL REFERENCES work_orders(id),
    technician_id UUID NOT NULL REFERENCES users(id),
    assigned_by UUID NOT NULL REFERENCES users(id),
    assignment_status VARCHAR(24) NOT NULL,
    assigned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unassigned_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_ta_work_order ON technician_assignments(work_order_id);
CREATE INDEX idx_ta_technician_status ON technician_assignments(technician_id, assignment_status);

-- 7. Status Updates / Activity Logs (Append-Only Audit Trail)
CREATE TABLE status_updates_activity_logs (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(32) NOT NULL,
    entity_id UUID NOT NULL,
    previous_status VARCHAR(32),
    new_status VARCHAR(32) NOT NULL,
    actor_id UUID NOT NULL,
    metadata TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_entity ON status_updates_activity_logs(entity_type, entity_id, created_at);

-- 8. Alerts / Events
CREATE TABLE alerts_events (
    id UUID PRIMARY KEY,
    work_order_id UUID REFERENCES work_orders(id),
    zone_id UUID REFERENCES service_zones(id),
    alert_type VARCHAR(40) NOT NULL,
    severity VARCHAR(24) NOT NULL,
    status VARCHAR(24) NOT NULL,
    message VARCHAR(500) NOT NULL,
    triggered_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_alerts_zone_status ON alerts_events(zone_id, status);
