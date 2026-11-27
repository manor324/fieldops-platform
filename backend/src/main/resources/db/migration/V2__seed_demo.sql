-- Seed demo organisations, users, memberships, categories, work orders, comments, and audit events
-- Demo password for all accounts: Password123!

INSERT INTO organisations (id, name, default_priority, default_due_days) VALUES
('11111111-1111-1111-1111-111111111111', 'Acme Facilities', 'MEDIUM', 7),
('22222222-2222-2222-2222-222222222222', 'Northstar Maintenance', 'HIGH', 5);

INSERT INTO users (id, email, password_hash, full_name, active) VALUES
('a0000001-0000-0000-0000-000000000001', 'admin@acme.test', '$2a$10$.2Y82rQTADJmcsLvKba2OuhYGubR1I5aMqSL.uUfH8B7jR72BG4p.', 'Alice Morgan', TRUE),
('a0000002-0000-0000-0000-000000000002', 'manager@acme.test', '$2a$10$.2Y82rQTADJmcsLvKba2OuhYGubR1I5aMqSL.uUfH8B7jR72BG4p.', 'Marcus Vance', TRUE),
('a0000003-0000-0000-0000-000000000003', 'staff@acme.test', '$2a$10$.2Y82rQTADJmcsLvKba2OuhYGubR1I5aMqSL.uUfH8B7jR72BG4p.', 'Samira Patel', TRUE),
('a0000004-0000-0000-0000-000000000004', 'staff2@acme.test', '$2a$10$.2Y82rQTADJmcsLvKba2OuhYGubR1I5aMqSL.uUfH8B7jR72BG4p.', 'Liam O''Connor', TRUE),
('b0000001-0000-0000-0000-000000000001', 'admin@northstar.test', '$2a$10$.2Y82rQTADJmcsLvKba2OuhYGubR1I5aMqSL.uUfH8B7jR72BG4p.', 'Nadia Chen', TRUE),
('b0000002-0000-0000-0000-000000000002', 'staff@northstar.test', '$2a$10$.2Y82rQTADJmcsLvKba2OuhYGubR1I5aMqSL.uUfH8B7jR72BG4p.', 'Noah Brooks', TRUE);

INSERT INTO memberships (id, organisation_id, user_id, role, active) VALUES
('aa000001-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'a0000001-0000-0000-0000-000000000001', 'ADMIN', TRUE),
('aa000002-0000-0000-0000-000000000002', '11111111-1111-1111-1111-111111111111', 'a0000002-0000-0000-0000-000000000002', 'MANAGER', TRUE),
('aa000003-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111', 'a0000003-0000-0000-0000-000000000003', 'STAFF', TRUE),
('aa000004-0000-0000-0000-000000000004', '11111111-1111-1111-1111-111111111111', 'a0000004-0000-0000-0000-000000000004', 'STAFF', TRUE),
('bb000001-0000-0000-0000-000000000001', '22222222-2222-2222-2222-222222222222', 'b0000001-0000-0000-0000-000000000001', 'ADMIN', TRUE),
('bb000002-0000-0000-0000-000000000002', '22222222-2222-2222-2222-222222222222', 'b0000002-0000-0000-0000-000000000002', 'STAFF', TRUE);

INSERT INTO work_order_categories (id, organisation_id, name, description, active) VALUES
('c1000001-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'HVAC', 'Heating, ventilation, and air conditioning systems', TRUE),
('c1000002-0000-0000-0000-000000000002', '11111111-1111-1111-1111-111111111111', 'Electrical', 'Lighting, panels, backup generators, and wiring', TRUE),
('c1000003-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111', 'Plumbing', 'Water supply, drainage, and boiler piping', TRUE),
('c2000001-0000-0000-0000-000000000001', '22222222-2222-2222-2222-222222222222', 'Refrigeration', 'Cold storage units and temperature sensors', TRUE),
('c2000002-0000-0000-0000-000000000002', '22222222-2222-2222-2222-222222222222', 'General Repairs', 'Doors, flooring, and structural maintenance', TRUE);

INSERT INTO work_orders (
    id, organisation_id, category_id, created_by_membership_id, assigned_to_membership_id,
    title, description, priority, status, location, due_date, version
) VALUES
(
    'd1000001-0000-0000-0000-000000000001',
    '11111111-1111-1111-1111-111111111111',
    'c1000001-0000-0000-0000-000000000001',
    'aa000001-0000-0000-0000-000000000001',
    NULL,
    'Chiller Unit 2 Vibration Check',
    'Inspect rooftop chiller unit #2 for unusual bearing vibration reported by night shift.',
    'HIGH',
    'OPEN',
    'Building A - Roof Plant',
    CURRENT_DATE + INTERVAL '3 days',
    0
),
(
    'd1000002-0000-0000-0000-000000000002',
    '11111111-1111-1111-1111-111111111111',
    'c1000002-0000-0000-0000-000000000002',
    'aa000002-0000-0000-0000-000000000002',
    'aa000003-0000-0000-0000-000000000003',
    'Emergency Exit Lighting Replacement',
    'Replace faulty battery packs in three emergency exit signs on the 4th floor east corridor.',
    'URGENT',
    'ASSIGNED',
    'Building B - Floor 4 East',
    CURRENT_DATE - INTERVAL '1 day',
    0
),
(
    'd1000003-0000-0000-0000-000000000003',
    '11111111-1111-1111-1111-111111111111',
    'c1000003-0000-0000-0000-000000000003',
    'aa000002-0000-0000-0000-000000000002',
    'aa000003-0000-0000-0000-000000000003',
    'Basement Sump Pump Seal Repair',
    'Replace worn mechanical seal on primary sump pump and verify float switch operation.',
    'MEDIUM',
    'IN_PROGRESS',
    'Building A - Sub-basement',
    CURRENT_DATE + INTERVAL '2 days',
    0
),
(
    'd1000004-0000-0000-0000-000000000004',
    '11111111-1111-1111-1111-111111111111',
    'c1000001-0000-0000-0000-000000000001',
    'aa000001-0000-0000-0000-000000000001',
    'aa000004-0000-0000-0000-000000000004',
    'Server Room Thermostat Calibration',
    'Calibrate primary and backup return-air sensors in MDF server room.',
    'HIGH',
    'BLOCKED',
    'HQ - Server Room 102',
    CURRENT_DATE + INTERVAL '1 day',
    0
),
(
    'd1000005-0000-0000-0000-000000000005',
    '11111111-1111-1111-1111-111111111111',
    'c1000002-0000-0000-0000-000000000002',
    'aa000002-0000-0000-0000-000000000002',
    'aa000004-0000-0000-0000-000000000004',
    'Loading Bay Breaker Panel Inspection',
    'Completed thermal scan and torque check on 400A distribution panel.',
    'LOW',
    'COMPLETED',
    'Warehouse - Loading Bay 3',
    CURRENT_DATE - INTERVAL '3 days',
    0
),
(
    'd2000001-0000-0000-0000-000000000001',
    '22222222-2222-2222-2222-222222222222',
    'c2000001-0000-0000-0000-000000000001',
    'bb000001-0000-0000-0000-000000000001',
    'bb000002-0000-0000-0000-000000000002',
    'Walk-in Freezer Evaporator Defrost',
    'Clear ice buildup on evaporator coils and test defrost timer cycle.',
    'URGENT',
    'IN_PROGRESS',
    'Northstar Depot - Cold Room A',
    CURRENT_DATE + INTERVAL '1 day',
    0
),
(
    'd2000002-0000-0000-0000-000000000002',
    '22222222-2222-2222-2222-222222222222',
    'c2000002-0000-0000-0000-000000000002',
    'bb000001-0000-0000-0000-000000000001',
    NULL,
    'Dock Door 4 Track Alignment',
    'Realign bent vertical roller track on dock door 4.',
    'MEDIUM',
    'OPEN',
    'Northstar Depot - Bay 4',
    CURRENT_DATE + INTERVAL '4 days',
    0
);

INSERT INTO work_order_comments (id, organisation_id, work_order_id, author_membership_id, body) VALUES
(
    'e1000001-0000-0000-0000-000000000001',
    '11111111-1111-1111-1111-111111111111',
    'd1000003-0000-0000-0000-000000000003',
    'aa000003-0000-0000-0000-000000000003',
    'Isolated pump valve and removed old seal assembly; installing replacement kit now.'
);

INSERT INTO audit_events (id, organisation_id, work_order_id, actor_membership_id, action_type, summary, details_json) VALUES
(
    'f1000001-0000-0000-0000-000000000001',
    '11111111-1111-1111-1111-111111111111',
    'd1000001-0000-0000-0000-000000000001',
    'aa000001-0000-0000-0000-000000000001',
    'WORK_ORDER_CREATED',
    'Created work order ''Chiller Unit 2 Vibration Check''',
    '{"priority":"HIGH","status":"OPEN"}'
),
(
    'f1000002-0000-0000-0000-000000000002',
    '11111111-1111-1111-1111-111111111111',
    'd1000003-0000-0000-0000-000000000003',
    'aa000003-0000-0000-0000-000000000003',
    'WORK_ORDER_STATUS_CHANGED',
    'Changed status from ASSIGNED to IN_PROGRESS',
    '{"from":"ASSIGNED","to":"IN_PROGRESS"}'
),
(
    'f2000001-0000-0000-0000-000000000001',
    '22222222-2222-2222-2222-222222222222',
    'd2000001-0000-0000-0000-000000000001',
    'bb000001-0000-0000-0000-000000000001',
    'WORK_ORDER_CREATED',
    'Created work order ''Walk-in Freezer Evaporator Defrost''',
    '{"priority":"URGENT","status":"IN_PROGRESS"}'
);
