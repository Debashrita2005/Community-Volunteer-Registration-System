-- ===================================================================
-- BCET Club & Event Management System - Sample Seed Data
-- All sample accounts below use password: Password@123
-- Default Super Admin (superadmin@bcetdgp.ac.in) is seeded by DataInitializer
-- ===================================================================

INSERT INTO clubs (name, code, description, contact_email, active, created_at)
VALUES
    ('Robonixx', 'ROBO',
     'BCET robotics and embedded systems club building autonomous bots, IoT prototypes, and hardware innovations.',
     'robonixx@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('GDG on BCET', 'GDG',
     'Google Developer Groups on Campus at BCET focusing on Cloud, Android, Web, Flutter, and AI study jams.',
     'gdg@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('Cyber Cell', 'CYBER',
     'Cybersecurity, ethical hacking, CTF training, and digital safety awareness society of BCET.',
     'cybercell@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('Code Vision', 'CODE',
     'Competitive programming, DSA mentorship, and hackathon preparation community at BCET.',
     'codevision@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('NSS', 'NSS',
     'National Service Scheme BCET unit dedicated to community service, blood donation, and social outreach.',
     'nss@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP);

INSERT INTO users (name, email, password, phone, roll_number, department, academic_year, section, role, active, created_at)
VALUES
    ('Aarav Chatterjee', 'robonixx.head@bcetdgp.ac.in', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '9800011101', 'BCET-ECE-23-012', 'ECE', 3, 'A', 'CLUB_HEAD', TRUE, CURRENT_TIMESTAMP),
    ('Sneha Mukherjee', 'gdg.head@bcetdgp.ac.in', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '9800011102', 'BCET-CSE-23-045', 'CSE', 3, 'B', 'CLUB_HEAD', TRUE, CURRENT_TIMESTAMP),
    ('Rohan Sen', 'student1@bcetdgp.ac.in', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '9800022201', 'BCET-CSE-24-101', 'CSE', 2, 'A', 'STUDENT', TRUE, CURRENT_TIMESTAMP),
    ('Ananya Das', 'student2@bcetdgp.ac.in', '$2a$10$LLuOdfnmBfLFYi5RaDOJ2ev6R8B2TA2oWOLFtZbPASdKa2mqR7rLO', '9800022202', 'BCET-IT-24-034', 'IT', 2, 'A', 'STUDENT', TRUE, CURRENT_TIMESTAMP);

INSERT INTO club_memberships (user_id, club_id, position, assigned_at)
VALUES
    ((SELECT id FROM users WHERE email = 'robonixx.head@bcetdgp.ac.in'),
     (SELECT id FROM clubs WHERE code = 'ROBO'),
     'CLUB_HEAD', CURRENT_TIMESTAMP),
    ((SELECT id FROM users WHERE email = 'gdg.head@bcetdgp.ac.in'),
     (SELECT id FROM clubs WHERE code = 'GDG'),
     'CLUB_HEAD', CURRENT_TIMESTAMP);

INSERT INTO events (title, description, club_id, category, event_date_from, event_date_to, start_time, end_time, venue, max_capacity, registration_deadline, status, certificate_enabled, auto_approve, qr_checkin_token, created_by_id, created_at)
VALUES
    ('RoboSprint Line Follower Workshop',
     'Hands-on robotics workshop covering IR sensor arrays, PID control, and Arduino line-follower bots.',
     (SELECT id FROM clubs WHERE code = 'ROBO'),
     'WORKSHOP',
     '2027-01-18',
     '2027-01-19',
     '10:00:00',
     '15:00:00',
     'BCET Robotics Lab, Block B',
     60,
     '2027-01-16 23:59:00',
     'UPCOMING',
     TRUE,
     TRUE,
     'bcet-robo-2027-qr-001',
     (SELECT id FROM users WHERE email = 'robonixx.head@bcetdgp.ac.in'),
     CURRENT_TIMESTAMP),

    ('GDG Cloud & Gemini Study Jam',
     'Interactive Google Cloud & generative AI hands-on session with badges and project demos.',
     (SELECT id FROM clubs WHERE code = 'GDG'),
     'SEMINAR',
     '2027-01-24',
     '2027-01-24',
     '11:00:00',
     '14:30:00',
     'BCET Main Auditorium',
     120,
     '2027-01-22 23:59:00',
     'UPCOMING',
     TRUE,
     FALSE,
     'bcet-gdg-2027-qr-002',
     (SELECT id FROM users WHERE email = 'gdg.head@bcetdgp.ac.in'),
     CURRENT_TIMESTAMP),

    ('Code Vision Winter Hackathon',
     '24-hour campus coding sprint solving real regional challenges in teams of 2-4.',
     (SELECT id FROM clubs WHERE code = 'CODE'),
     'HACKATHON',
     '2026-11-20',
     '2026-11-21',
     '09:00:00',
     '18:00:00',
     'Central Seminar Hall',
     80,
     '2026-11-18 23:59:00',
     'COMPLETED',
     TRUE,
     TRUE,
     'bcet-code-2026-qr-003',
     (SELECT id FROM users WHERE email = 'gdg.head@bcetdgp.ac.in'),
     CURRENT_TIMESTAMP);

INSERT INTO registrations (student_id, event_id, status, registered_at)
VALUES
    ((SELECT id FROM users WHERE email = 'student1@bcetdgp.ac.in'),
     (SELECT id FROM events WHERE title = 'Code Vision Winter Hackathon'),
     'APPROVED',
     CURRENT_TIMESTAMP),
    ((SELECT id FROM users WHERE email = 'student1@bcetdgp.ac.in'),
     (SELECT id FROM events WHERE title = 'GDG Cloud & Gemini Study Jam'),
     'PENDING',
     CURRENT_TIMESTAMP);

INSERT INTO attendance (registration_id, present, marked_by_id, marked_at)
VALUES
    ((SELECT r.id FROM registrations r
      JOIN users u ON r.student_id = u.id
      JOIN events e ON r.event_id = e.id
      WHERE u.email = 'student1@bcetdgp.ac.in' AND e.title = 'Code Vision Winter Hackathon'),
     TRUE,
     (SELECT id FROM users WHERE email = 'gdg.head@bcetdgp.ac.in'),
     CURRENT_TIMESTAMP);

INSERT INTO certificates (student_id, event_id, certificate_number, issued_date, verification_code)
VALUES
    ((SELECT id FROM users WHERE email = 'student1@bcetdgp.ac.in'),
     (SELECT id FROM events WHERE title = 'Code Vision Winter Hackathon'),
     'BCET-CODE-2026-0001',
     '2026-11-22',
     'bcet-verify-code-2026-0001');
