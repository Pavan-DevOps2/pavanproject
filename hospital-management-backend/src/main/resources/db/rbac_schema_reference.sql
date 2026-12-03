-- =============================================================================
-- CarePoint HMS - Role-Based Access Control (RBAC) & Audit Reference DDL (MySQL)
-- Note: Hibernate (spring.jpa.hibernate.ddl-auto=update) automatically manages
--       these tables & columns at startup. This script serves as an idempotent
--       SQL reference for manual DBA inspection or pre-provisioning.
-- =============================================================================

CREATE TABLE IF NOT EXISTS app_role (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(40)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(300) NULL,
    active      BIT(1)       NOT NULL DEFAULT b'1',
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by  VARCHAR(80)  NULL DEFAULT 'SYSTEM',
    updated_by  VARCHAR(80)  NULL DEFAULT 'SYSTEM'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS app_permission (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(64)  NOT NULL UNIQUE,
    module      VARCHAR(40)  NOT NULL,
    name        VARCHAR(120) NOT NULL,
    description VARCHAR(250) NULL,
    active      BIT(1)       NOT NULL DEFAULT b'1',
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by  VARCHAR(80)  NULL DEFAULT 'SYSTEM',
    updated_by  VARCHAR(80)  NULL DEFAULT 'SYSTEM'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS app_role_permission (
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_arp_role FOREIGN KEY (role_id) REFERENCES app_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_arp_perm FOREIGN KEY (permission_id) REFERENCES app_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS app_user (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_code        VARCHAR(32)  NULL UNIQUE,
    username             VARCHAR(60)  NOT NULL UNIQUE,
    password_hash        VARCHAR(120) NOT NULL,
    full_name            VARCHAR(120) NOT NULL,
    email                VARCHAR(120) NULL UNIQUE,
    mobile_number        VARCHAR(20)  NULL,
    designation          VARCHAR(80)  NULL,
    department           VARCHAR(80)  NULL,
    role_id              BIGINT       NOT NULL,
    active               BIT(1)       NOT NULL DEFAULT b'1',
    locked               BIT(1)       NOT NULL DEFAULT b'0',
    failed_attempts      INT          NOT NULL DEFAULT 0,
    must_change_password BIT(1)       NOT NULL DEFAULT b'0',
    last_login_at        DATETIME(6)  NULL,
    created_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by           VARCHAR(80)  NULL DEFAULT 'SYSTEM',
    updated_by           VARCHAR(80)  NULL DEFAULT 'SYSTEM',
    INDEX idx_app_user_username (username),
    CONSTRAINT fk_app_user_role FOREIGN KEY (role_id) REFERENCES app_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS app_login_audit (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(60)  NOT NULL,
    user_id    BIGINT       NULL,
    status     VARCHAR(24)  NOT NULL,
    ip_address VARCHAR(64)  NULL,
    user_agent VARCHAR(255) NULL,
    event_time DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_login_audit_user (username),
    INDEX idx_login_audit_time (event_time),
    CONSTRAINT fk_login_audit_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Accountability audit columns on core clinical tables
ALTER TABLE patients
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(80) NULL;

ALTER TABLE op_consultations
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(80) NULL;

ALTER TABLE ip_admissions
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(80) NULL;
