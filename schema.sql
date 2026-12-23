-- GearVault starter schema, reconstructed from the Java DAOs.
-- Run on a new local MySQL 8.0.16+ database. This is not a migration.
-- CREATE DATABASE deliberately fails if that name is already in use.
-- Stop on the first error. No users or passwords are seeded.
CREATE DATABASE university_equipment_tracker_2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE university_equipment_tracker_2;

CREATE TABLE clubs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(60) NOT NULL DEFAULT 'General',
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('COORDINATOR','ORGANIZER') NOT NULL,
    club_id BIGINT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    last_login DATETIME,
    FOREIGN KEY (club_id) REFERENCES clubs(id),
    CHECK (role <> 'ORGANIZER' OR club_id IS NOT NULL)
) ENGINE=InnoDB;

CREATE TABLE equipment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(60) NOT NULL,
    description VARCHAR(500),
    status ENUM('AVAILABLE','MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE equipment_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    club_id BIGINT NOT NULL,
    requested_by BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    event_name VARCHAR(150) NOT NULL,
    event_details VARCHAR(500),
    venue VARCHAR(120),
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    status ENUM('PENDING','APPROVED','REJECTED','ISSUED','RETURNED','CANCELLED')
        NOT NULL DEFAULT 'PENDING',
    conflict_flag BOOLEAN NOT NULL DEFAULT FALSE,
    coordinator_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    issued_by BIGINT,
    issued_at DATETIME,
    issue_notes TEXT,
    returned_by BIGINT,
    returned_at DATETIME,
    return_condition ENUM('GOOD','DAMAGED','LOST'),
    return_notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (club_id) REFERENCES clubs(id),
    FOREIGN KEY (requested_by) REFERENCES users(id),
    FOREIGN KEY (equipment_id) REFERENCES equipment(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id),
    FOREIGN KEY (issued_by) REFERENCES users(id),
    FOREIGN KEY (returned_by) REFERENCES users(id),
    CHECK (end_time > start_time),
    INDEX idx_asset_window (equipment_id, status, start_time, end_time),
    INDEX idx_club_history (club_id, created_at),
    INDEX idx_request_due (status, end_time)
) ENGINE=InnoDB;
