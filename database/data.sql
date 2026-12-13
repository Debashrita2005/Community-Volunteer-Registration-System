-- ===================================================================
-- BCET Club & Event Management System - Initial Club & User Seed Data
-- All sample accounts below use password: Password@123
-- Default Super Admin (superadmin@bcetdgp.ac.in) is seeded by DataInitializer
-- No sample/fake events are seeded; events appear only when hosted by Admin.
-- ===================================================================

INSERT INTO clubs (name, code, description, logo_path, contact_email, active, created_at)
VALUES
    ('Robonixx', 'ROBO',
     'BCET robotics and embedded systems club building autonomous bots, IoT prototypes, and hardware innovations.',
     '/images/clubs/robonixx.png', 'robonixx@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('GDG on BCET', 'GDG',
     'Google Developer Groups on Campus at BCET focusing on Cloud, Android, Web, Flutter, and AI study jams.',
     '/images/clubs/gdg.png', 'gdg@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('Cyber Cell', 'CYBER',
     'Cybersecurity, ethical hacking, CTF training, and digital safety awareness society of BCET.',
     '/images/clubs/cyber-cell.png', 'cybercell@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('Code Vision', 'CODE',
     'Competitive programming, DSA mentorship, and hackathon preparation community at BCET.',
     '/images/clubs/code-vision.jpg', 'codevision@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP),
    ('NSS', 'NSS',
     'National Service Scheme BCET unit dedicated to community service, blood donation, and social outreach.',
     '/images/clubs/nss.png', 'nss@bcetdgp.ac.in', TRUE, CURRENT_TIMESTAMP);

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
