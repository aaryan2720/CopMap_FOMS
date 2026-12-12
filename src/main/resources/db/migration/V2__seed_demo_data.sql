-- Seed Departments
INSERT INTO teams_departments (id, name, code) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Electrical Grid Operations', 'ELEC'),
    ('22222222-2222-2222-2222-222222222222', 'Water & Pipeline Maintenance', 'WATER');

-- Seed Operational Zones
INSERT INTO service_zones (id, name, region_code, center_lat, center_lng) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'North Metro Zone', 'NORTH-01', 28.704100, 77.102500),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'South Industrial Zone', 'SOUTH-01', 28.535500, 77.391000);

-- Seed Demo Users across all RBAC Roles
INSERT INTO users (id, email, full_name, role, department_id, primary_zone_id, active) VALUES
    ('00000000-0000-0000-0000-000000000001', 'requester@copmap.in', 'Aarav Sharma (Requester)', 'REQUESTER', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', TRUE),
    ('00000000-0000-0000-0000-000000000002', 'planner@copmap.in', 'Priya Nair (Ops Manager)', 'OPERATIONS_MANAGER', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', TRUE),
    ('00000000-0000-0000-0000-000000000003', 'tech1@copmap.in', 'Rohan Verma (Field Tech 1)', 'FIELD_TECHNICIAN', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', TRUE),
    ('00000000-0000-0000-0000-000000000004', 'tech2@copmap.in', 'Vikram Singh (Field Tech 2)', 'FIELD_TECHNICIAN', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', TRUE),
    ('00000000-0000-0000-0000-000000000005', 'supervisor@copmap.in', 'Meera Iyer (Regional Supervisor)', 'REGIONAL_SUPERVISOR', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', TRUE);
