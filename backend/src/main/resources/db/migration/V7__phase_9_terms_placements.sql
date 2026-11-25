-- Phase 9: academic terms, OJT enrollment, placements, company supervisors, and MOA validity.

ALTER TABLE company_profiles
    ADD COLUMN moa_reference VARCHAR(150) NULL AFTER verified_at,
    ADD COLUMN moa_valid_from DATE NULL AFTER moa_reference,
    ADD COLUMN moa_valid_until DATE NULL AFTER moa_valid_from;

CREATE TABLE academic_terms (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    school_year VARCHAR(20) NOT NULL,
    semester VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    required_hours DECIMAL(7, 2) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'0',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_academic_terms_active (active),
    CONSTRAINT chk_academic_terms_semester CHECK (semester IN ('FIRST', 'SECOND', 'SUMMER')),
    CONSTRAINT chk_academic_terms_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_academic_terms_hours CHECK (required_hours > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE ojt_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    term_id BIGINT NOT NULL,
    required_hours DECIMAL(7, 2) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    enrolled_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    approved_at DATETIME(6) NULL,
    approved_by BIGINT NULL,
    notes VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_ojt_enrollments_student_term (student_id, term_id),
    KEY idx_ojt_enrollments_term_status (term_id, status),
    CONSTRAINT fk_ojt_enrollments_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_ojt_enrollments_term FOREIGN KEY (term_id) REFERENCES academic_terms (id),
    CONSTRAINT fk_ojt_enrollments_approver FOREIGN KEY (approved_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_ojt_enrollments_status CHECK (status IN ('PENDING', 'ACTIVE', 'COMPLETED', 'WITHDRAWN')),
    CONSTRAINT chk_ojt_enrollments_hours CHECK (required_hours > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE company_supervisors (
    id BIGINT NOT NULL AUTO_INCREMENT,
    company_id BIGINT NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(50) NULL,
    position VARCHAR(120) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_company_supervisors_email (company_id, email),
    KEY idx_company_supervisors_company (company_id),
    CONSTRAINT fk_company_supervisors_company FOREIGN KEY (company_id) REFERENCES company_profiles (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE placements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    enrollment_id BIGINT NULL,
    supervisor_id BIGINT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_placements_application (application_id),
    KEY idx_placements_enrollment (enrollment_id),
    KEY idx_placements_supervisor (supervisor_id),
    CONSTRAINT fk_placements_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_placements_enrollment FOREIGN KEY (enrollment_id) REFERENCES ojt_enrollments (id) ON DELETE SET NULL,
    CONSTRAINT fk_placements_supervisor FOREIGN KEY (supervisor_id) REFERENCES company_supervisors (id) ON DELETE SET NULL,
    CONSTRAINT chk_placements_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'TERMINATED')),
    CONSTRAINT chk_placements_dates CHECK (end_date IS NULL OR end_date >= start_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Existing accepted applications become active placements; term/enrollment stay null
-- until a coordinator creates a term and enrolls the student.
INSERT INTO placements (application_id, start_date, status)
SELECT a.id, i.start_date, 'ACTIVE'
FROM applications a
JOIN internships i ON i.id = a.internship_id
WHERE a.status = 'ACCEPTED'
  AND NOT EXISTS (SELECT 1 FROM placements p WHERE p.application_id = a.id);
