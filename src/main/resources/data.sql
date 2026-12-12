-- ===================================================================
-- Community Volunteer Registration System - Sample Seed Data
-- Portable across MySQL 8+ and H2 (MySQL mode)
-- All sample accounts below use password: Password@123
-- Default admin (admin@example.com / Admin@123) is seeded by DataInitializer
-- ===================================================================

INSERT INTO users (name, email, password, phone, address, role, active, created_at)
VALUES
    ('Alex Rivera', 'coordinator@example.com', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '555-0101', '100 Civic Center Blvd', 'COORDINATOR', TRUE, CURRENT_TIMESTAMP),
    ('Priya Nair', 'coordinator2@example.com', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '555-0102', '200 Parkside Ave', 'COORDINATOR', TRUE, CURRENT_TIMESTAMP),
    ('Jordan Lee', 'volunteer1@example.com', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '555-0201', '45 Oak Street', 'VOLUNTEER', TRUE, CURRENT_TIMESTAMP),
    ('Maya Patel', 'volunteer2@example.com', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '555-0202', '78 Maple Road', 'VOLUNTEER', TRUE, CURRENT_TIMESTAMP);

INSERT INTO events (name, description, category, event_date, start_time, end_time, location, max_capacity, status, coordinator_id, duration_hours)
VALUES
    ('Riverside Tree Plantation Drive',
     'Join us in planting 300 native saplings along the Riverside Greenway to restore urban canopy.',
     'TREE_PLANTATION',
     '2027-01-15',
     '08:00:00',
     '12:00:00',
     'Riverside Greenway Park',
     40,
     'UPCOMING',
     (SELECT id FROM users WHERE email = 'coordinator@example.com'),
     4.0),

    ('Community Blood Donation Camp',
     'Annual neighborhood blood donation camp in partnership with City Red Cross.',
     'BLOOD_DONATION',
     '2027-01-22',
     '09:00:00',
     '14:00:00',
     'Downtown Community Hall',
     60,
     'UPCOMING',
     (SELECT id FROM users WHERE email = 'coordinator2@example.com'),
     5.0),

    ('Beach & Boardwalk Cleanliness Initiative',
     'Morning coastal cleanup drive with gloves, sorting bags, and refreshments provided.',
     'CLEANLINESS',
     '2026-11-15',
     '07:30:00',
     '10:30:00',
     'Sunset Bay Beach',
     35,
     'COMPLETED',
     (SELECT id FROM users WHERE email = 'coordinator@example.com'),
     3.0),

    ('Weekend Community Food Distribution',
     'Help pack and distribute warm meals and grocery kits to local families in need.',
     'FOOD_DISTRIBUTION',
     '2027-01-10',
     '10:00:00',
     '13:30:00',
     'Eastside Shelter Hub',
     25,
     'UPCOMING',
     (SELECT id FROM users WHERE email = 'coordinator2@example.com'),
     3.5);

INSERT INTO registrations (volunteer_id, event_id, status, registered_at)
VALUES
    ((SELECT id FROM users WHERE email = 'volunteer1@example.com'),
     (SELECT id FROM events WHERE name = 'Beach & Boardwalk Cleanliness Initiative'),
     'APPROVED',
     CURRENT_TIMESTAMP),
    ((SELECT id FROM users WHERE email = 'volunteer1@example.com'),
     (SELECT id FROM events WHERE name = 'Weekend Community Food Distribution'),
     'APPROVED',
     CURRENT_TIMESTAMP),
    ((SELECT id FROM users WHERE email = 'volunteer2@example.com'),
     (SELECT id FROM events WHERE name = 'Weekend Community Food Distribution'),
     'PENDING',
     CURRENT_TIMESTAMP);

INSERT INTO attendance (registration_id, present, hours_completed, marked_by_id, marked_at)
VALUES
    ((SELECT r.id FROM registrations r
      JOIN users u ON r.volunteer_id = u.id
      JOIN events e ON r.event_id = e.id
      WHERE u.email = 'volunteer1@example.com' AND e.name = 'Beach & Boardwalk Cleanliness Initiative'),
     TRUE,
     3.0,
     (SELECT id FROM users WHERE email = 'coordinator@example.com'),
     CURRENT_TIMESTAMP);
