-- Phase 11: evaluations, completion sign-off, and certificate lifecycle.

CREATE TABLE evaluation_templates (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    role VARCHAR(32) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_evaluation_templates_role_active (role, active),
    CONSTRAINT chk_evaluation_templates_role CHECK (role IN ('STUDENT', 'SUPERVISOR', 'COORDINATOR'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE evaluation_criteria (
    id BIGINT NOT NULL AUTO_INCREMENT,
    template_id BIGINT NOT NULL,
    label VARCHAR(150) NOT NULL,
    description VARCHAR(500) NULL,
    max_score DECIMAL(5, 2) NOT NULL DEFAULT 5.00,
    weight DECIMAL(5, 2) NOT NULL DEFAULT 1.00,
    display_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_evaluation_criteria_template (template_id, display_order),
    CONSTRAINT fk_evaluation_criteria_template FOREIGN KEY (template_id) REFERENCES evaluation_templates (id) ON DELETE CASCADE,
    CONSTRAINT chk_evaluation_criteria_score CHECK (max_score > 0),
    CONSTRAINT chk_evaluation_criteria_weight CHECK (weight > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE evaluations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    template_id BIGINT NOT NULL,
    evaluator_user_id BIGINT NOT NULL,
    evaluator_role VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    total_score DECIMAL(5, 2) NOT NULL,
    comments VARCHAR(2000) NULL,
    submitted_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_evaluations_application_template_user (application_id, template_id, evaluator_user_id),
    KEY idx_evaluations_application_role (application_id, evaluator_role),
    CONSTRAINT fk_evaluations_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluations_template FOREIGN KEY (template_id) REFERENCES evaluation_templates (id),
    CONSTRAINT fk_evaluations_user FOREIGN KEY (evaluator_user_id) REFERENCES users (id),
    CONSTRAINT chk_evaluations_role CHECK (evaluator_role IN ('STUDENT', 'SUPERVISOR', 'COORDINATOR')),
    CONSTRAINT chk_evaluations_status CHECK (status IN ('SUBMITTED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE evaluation_scores (
    id BIGINT NOT NULL AUTO_INCREMENT,
    evaluation_id BIGINT NOT NULL,
    criterion_id BIGINT NOT NULL,
    score DECIMAL(5, 2) NOT NULL,
    comment VARCHAR(500) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_evaluation_scores_criterion (evaluation_id, criterion_id),
    CONSTRAINT fk_evaluation_scores_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluations (id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_scores_criterion FOREIGN KEY (criterion_id) REFERENCES evaluation_criteria (id),
    CONSTRAINT chk_evaluation_scores_non_negative CHECK (score >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE completion_signoffs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    exit_interview_complete BIT(1) NOT NULL DEFAULT b'0',
    clearance_complete BIT(1) NOT NULL DEFAULT b'0',
    signed_off_by BIGINT NULL,
    signed_off_at DATETIME(6) NULL,
    notes VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_completion_signoffs_application (application_id),
    CONSTRAINT fk_completion_signoffs_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_completion_signoffs_user FOREIGN KEY (signed_off_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

ALTER TABLE certificates
    DROP INDEX uq_certificates_application,
    ADD COLUMN revoked_at DATETIME(6) NULL AFTER pdf_key,
    ADD COLUMN revoked_by BIGINT NULL AFTER revoked_at,
    ADD COLUMN revocation_reason VARCHAR(1000) NULL AFTER revoked_by,
    ADD COLUMN replaces_certificate_id BIGINT NULL AFTER revocation_reason,
    ADD KEY idx_certificates_application (application_id),
    ADD KEY idx_certificates_active (application_id, revoked_at),
    ADD CONSTRAINT fk_certificates_revoked_by FOREIGN KEY (revoked_by) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_certificates_replaces FOREIGN KEY (replaces_certificate_id) REFERENCES certificates (id) ON DELETE SET NULL;
