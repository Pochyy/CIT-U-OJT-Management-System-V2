-- Phase 2: coordinator invites and student verification status.

ALTER TABLE student_profiles
    ADD COLUMN verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' AFTER phone,
    ADD COLUMN verified_at DATETIME(6) NULL AFTER verification_status,
    ADD CONSTRAINT chk_student_verification CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'));

CREATE TABLE coordinator_invites (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    invited_by BIGINT NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used_at DATETIME(6) NULL,
    used_by BIGINT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_coordinator_invites_token (token_hash),
    KEY idx_coordinator_invites_email (email),
    KEY idx_coordinator_invites_expiry (expires_at),
    CONSTRAINT fk_coordinator_invites_inviter FOREIGN KEY (invited_by) REFERENCES users (id),
    CONSTRAINT fk_coordinator_invites_used_by FOREIGN KEY (used_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX idx_documents_status_created
    ON documents (status, created_at);
