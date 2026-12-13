-- ===================================================================
-- BCET Club & Event Management System - MySQL Schema
-- ===================================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    roll_number VARCHAR(40),
    department VARCHAR(20),
    academic_year INT,
    section VARCHAR(10),
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_bcet_user_email UNIQUE (email),
    CONSTRAINT uk_bcet_user_roll UNIQUE (roll_number),
    INDEX idx_bcet_user_role (role),
    INDEX idx_bcet_user_dept (department),
    INDEX idx_bcet_user_active (active)
);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token VARCHAR(100) NOT NULL,
    user_id BIGINT NOT NULL,
    expires_at DATETIME NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_reset_token UNIQUE (token),
    INDEX idx_reset_user (user_id),
    CONSTRAINT fk_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS clubs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(12) NOT NULL,
    description TEXT NOT NULL,
    logo_path VARCHAR(255),
    contact_email VARCHAR(150),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_club_name UNIQUE (name),
    CONSTRAINT uk_club_code UNIQUE (code),
    INDEX idx_club_active (active)
);

CREATE TABLE IF NOT EXISTS club_memberships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    club_id BIGINT NOT NULL,
    position VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_membership_user_club UNIQUE (user_id, club_id),
    INDEX idx_membership_user (user_id),
    INDEX idx_membership_club (club_id),
    INDEX idx_membership_position (position),
    CONSTRAINT fk_membership_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_membership_club FOREIGN KEY (club_id) REFERENCES clubs(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    club_id BIGINT NOT NULL,
    category VARCHAR(30) NOT NULL DEFAULT 'OTHER',
    event_date_from DATE NOT NULL,
    event_date_to DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    venue VARCHAR(200) NOT NULL,
    max_capacity INT NOT NULL,
    registration_deadline DATETIME NOT NULL,
    poster_path VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'UPCOMING',
    certificate_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    auto_approve BOOLEAN NOT NULL DEFAULT FALSE,
    event_mode VARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
    registration_link VARCHAR(500),
    qr_checkin_token VARCHAR(64),
    created_by_id BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_bcet_event_club (club_id),
    INDEX idx_bcet_event_date_from (event_date_from),
    INDEX idx_bcet_event_category (category),
    INDEX idx_bcet_event_status (status),
    CONSTRAINT fk_event_club FOREIGN KEY (club_id) REFERENCES clubs(id) ON DELETE CASCADE,
    CONSTRAINT fk_event_created_by FOREIGN KEY (created_by_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS registrations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    registered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_reg_student_event UNIQUE (student_id, event_id),
    INDEX idx_bcet_reg_student (student_id),
    INDEX idx_bcet_reg_event (event_id),
    INDEX idx_bcet_reg_status (status),
    CONSTRAINT fk_reg_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    registration_id BIGINT NOT NULL,
    present BOOLEAN NOT NULL DEFAULT FALSE,
    marked_by_id BIGINT NOT NULL,
    marked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_bcet_att_reg UNIQUE (registration_id),
    INDEX idx_bcet_att_marked_by (marked_by_id),
    CONSTRAINT fk_bcet_att_reg FOREIGN KEY (registration_id) REFERENCES registrations(id) ON DELETE CASCADE,
    CONSTRAINT fk_bcet_att_marked_by FOREIGN KEY (marked_by_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS certificates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    certificate_number VARCHAR(60) NOT NULL,
    issued_date DATE NOT NULL,
    verification_code VARCHAR(64) NOT NULL,
    CONSTRAINT uk_bcet_cert_number UNIQUE (certificate_number),
    CONSTRAINT uk_bcet_cert_verification UNIQUE (verification_code),
    CONSTRAINT uk_bcet_cert_student_event UNIQUE (student_id, event_id),
    INDEX idx_bcet_cert_student (student_id),
    INDEX idx_bcet_cert_event (event_id),
    CONSTRAINT fk_bcet_cert_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_bcet_cert_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(35) NOT NULL DEFAULT 'GENERAL',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_bcet_notif_user_read (user_id, is_read),
    INDEX idx_bcet_notif_created (created_at),
    CONSTRAINT fk_bcet_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS certificate_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_name VARCHAR(200) NOT NULL,
    college_logo_path VARCHAR(255),
    principal_name VARCHAR(120) NOT NULL,
    principal_title VARCHAR(120),
    principal_signature_path VARCHAR(255),
    coordinator_name VARCHAR(120) NOT NULL,
    coordinator_title VARCHAR(120),
    coordinator_signature_path VARCHAR(255),
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
