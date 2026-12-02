-- Central Laboratory Master Schema & Idempotent Seed Script (MySQL 8+)
-- Aligned with JPA entities under com.hospital.management.entity.Lab*

CREATE TABLE IF NOT EXISTS lab_department (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    display_order INT NOT NULL DEFAULT 1,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_department_code UNIQUE (code),
    INDEX idx_lab_dept_name (name),
    INDEX idx_lab_dept_active (active)
);

CREATE TABLE IF NOT EXISTS lab_sample_type (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sample_code VARCHAR(32) NOT NULL,
    sample_name VARCHAR(120) NOT NULL,
    container_name VARCHAR(120),
    description VARCHAR(500),
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_sample_code UNIQUE (sample_code),
    INDEX idx_lab_sample_name (sample_name),
    INDEX idx_lab_sample_active (active)
);

CREATE TABLE IF NOT EXISTS lab_test (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_code VARCHAR(32) NOT NULL,
    test_name VARCHAR(160) NOT NULL,
    department_id BIGINT NOT NULL,
    test_category VARCHAR(80),
    test_type VARCHAR(32) NOT NULL,
    default_sample_type_id BIGINT NULL,
    tat_hours INT NOT NULL DEFAULT 4,
    test_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    outsourced TINYINT(1) NOT NULL DEFAULT 0,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_test_code UNIQUE (test_code),
    CONSTRAINT fk_lab_test_dept FOREIGN KEY (department_id) REFERENCES lab_department(id),
    CONSTRAINT fk_lab_test_default_sample FOREIGN KEY (default_sample_type_id) REFERENCES lab_sample_type(id),
    INDEX idx_lab_test_name (test_name),
    INDEX idx_lab_test_dept (department_id),
    INDEX idx_lab_test_active (active)
);

CREATE TABLE IF NOT EXISTS lab_test_sample_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_id BIGINT NOT NULL,
    sample_type_id BIGINT NOT NULL,
    default_sample TINYINT(1) NOT NULL DEFAULT 0,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_test_sample UNIQUE (test_id, sample_type_id),
    CONSTRAINT fk_lab_tsm_test FOREIGN KEY (test_id) REFERENCES lab_test(id),
    CONSTRAINT fk_lab_tsm_sample FOREIGN KEY (sample_type_id) REFERENCES lab_sample_type(id),
    INDEX idx_lab_tsm_test (test_id),
    INDEX idx_lab_tsm_sample (sample_type_id)
);

CREATE TABLE IF NOT EXISTS lab_test_parameter (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_id BIGINT NOT NULL,
    parameter_code VARCHAR(40) NOT NULL,
    parameter_name VARCHAR(140) NOT NULL,
    group_header VARCHAR(100),
    unit VARCHAR(48),
    data_type VARCHAR(24) NOT NULL DEFAULT 'NUMERIC',
    allowed_options VARCHAR(500),
    decimal_places INT DEFAULT 2,
    display_order INT NOT NULL DEFAULT 1,
    required TINYINT(1) NOT NULL DEFAULT 1,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_param_code UNIQUE (test_id, parameter_code),
    CONSTRAINT fk_lab_param_test FOREIGN KEY (test_id) REFERENCES lab_test(id),
    INDEX idx_lab_param_test_order (test_id, display_order)
);

CREATE TABLE IF NOT EXISTS lab_reference_range (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parameter_id BIGINT NOT NULL,
    gender VARCHAR(16) NOT NULL DEFAULT 'ALL',
    min_age_days INT,
    max_age_days INT,
    normal_low DECIMAL(12, 4),
    normal_high DECIMAL(12, 4),
    critical_low DECIMAL(12, 4),
    critical_high DECIMAL(12, 4),
    display_range VARCHAR(160),
    method_name VARCHAR(120),
    effective_from DATE,
    effective_to DATE,
    applicable_conditions VARCHAR(300),
    approved TINYINT(1) NOT NULL DEFAULT 0,
    approved_by VARCHAR(80),
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT fk_lab_ref_param FOREIGN KEY (parameter_id) REFERENCES lab_test_parameter(id),
    INDEX idx_lab_ref_param (parameter_id, active)
);

CREATE TABLE IF NOT EXISTS lab_report_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_code VARCHAR(32) NOT NULL,
    template_name VARCHAR(140) NOT NULL,
    template_type VARCHAR(24) NOT NULL DEFAULT 'PARAMETER',
    template_version INT NOT NULL DEFAULT 1,
    header_note VARCHAR(400),
    footer_disclaimer VARCHAR(600),
    signatory_title VARCHAR(120),
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_template_code UNIQUE (template_code),
    INDEX idx_lab_template_type (template_type),
    INDEX idx_lab_template_active (active)
);

CREATE TABLE IF NOT EXISTS lab_test_report_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_id BIGINT NOT NULL,
    template_id BIGINT NOT NULL,
    default_mapping TINYINT(1) NOT NULL DEFAULT 0,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_test_template UNIQUE (test_id, template_id),
    CONSTRAINT fk_lab_trm_test FOREIGN KEY (test_id) REFERENCES lab_test(id),
    CONSTRAINT fk_lab_trm_template FOREIGN KEY (template_id) REFERENCES lab_report_template(id),
    INDEX idx_lab_trm_test (test_id)
);

CREATE TABLE IF NOT EXISTS lab_report_parameter_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_report_mapping_id BIGINT NOT NULL,
    parameter_id BIGINT NOT NULL,
    display_order INT NOT NULL DEFAULT 1,
    visible TINYINT(1) NOT NULL DEFAULT 1,
    custom_label VARCHAR(140),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    created_by VARCHAR(80),
    updated_by VARCHAR(80),
    CONSTRAINT uk_lab_rpt_param UNIQUE (test_report_mapping_id, parameter_id),
    CONSTRAINT fk_lab_rpm_trm FOREIGN KEY (test_report_mapping_id) REFERENCES lab_test_report_mapping(id),
    CONSTRAINT fk_lab_rpm_param FOREIGN KEY (parameter_id) REFERENCES lab_test_parameter(id),
    INDEX idx_lab_rpm_trm_order (test_report_mapping_id, display_order)
);

-- Seed Data is automatically inserted idempotently on startup by LabMasterSeedService.java
-- Manual idempotent department inserts example:
INSERT IGNORE INTO lab_department (code, name, description, display_order, active, created_at, updated_at, created_by, updated_by)
VALUES
 ('HEM', 'Hematology', 'Blood cells, coagulation, and hemoglobin studies', 1, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('BIO', 'Clinical Biochemistry', 'Liver, renal, lipid, glucose, and metabolic panels', 2, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('CPH', 'Clinical Pathology', 'Urine, stool, and body fluid microscopy', 3, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('MIC', 'Microbiology', 'Culture and antibiotic sensitivity testing', 4, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('SER', 'Serology / Immunology', 'Infectious serology and immune markers', 5, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('HIS', 'Histopathology', 'Surgical biopsy tissue examination', 6, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('CYP', 'Cytopathology', 'FNAC and cellular smear examination', 7, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('BBK', 'Blood Bank / Transfusion Medicine', 'Blood grouping and compatibility cross matching', 8, 1, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
 ('MOL', 'Molecular Diagnostics', 'PCR and nucleic acid assays', 9, 0, NOW(), NOW(), 'SYSTEM', 'SYSTEM');
