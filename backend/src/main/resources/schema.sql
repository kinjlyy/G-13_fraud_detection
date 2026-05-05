-- ============================================
-- G-13 Fraud Detection System - Database Schema
-- ============================================

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255),
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS login_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    ip_address VARCHAR(45) NOT NULL,
    user_agent TEXT,
    country VARCHAR(100),
    city VARCHAR(100),
    latitude DOUBLE,
    longitude DOUBLE,
    device_type VARCHAR(100),
    browser VARCHAR(100),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    risk_score DOUBLE DEFAULT 0.0,
    action_taken VARCHAR(50) DEFAULT 'ALLOWED',
    risk_reasons TEXT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_login_ip (ip_address),
    INDEX idx_login_user (user_id),
    INDEX idx_login_timestamp (timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS blocked_ips (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ip_address VARCHAR(45) NOT NULL UNIQUE,
    reason VARCHAR(500),
    blocked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NULL,
    INDEX idx_blocked_ip (ip_address)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS known_devices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    device_fingerprint VARCHAR(500) NOT NULL,
    last_seen TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_known_device_user (user_id),
    UNIQUE KEY uk_user_device (user_id, device_fingerprint)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed a test user (password: password123 — BCrypt hash)
INSERT IGNORE INTO users (email, full_name, password_hash) VALUES
('admin@g13.com', 'Admin User', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy');

-- Admin config table (created automatically by JPA, but seed defaults)
CREATE TABLE IF NOT EXISTS admin_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    max_failed_attempts INT DEFAULT 5,
    velocity_window_seconds INT DEFAULT 60,
    flagged_countries VARCHAR(1000) DEFAULT '',
    impossible_travel_enabled BOOLEAN DEFAULT TRUE,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO admin_config (id, max_failed_attempts, velocity_window_seconds, flagged_countries, impossible_travel_enabled)
VALUES (1, 5, 60, '', TRUE);
