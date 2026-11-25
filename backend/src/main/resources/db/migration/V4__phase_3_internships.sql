-- Phase 3: relational skills, application text sizing, and notification body sizing.

CREATE TABLE internship_skills (
    internship_id BIGINT NOT NULL,
    skill VARCHAR(100) NOT NULL,
    PRIMARY KEY (internship_id, skill),
    CONSTRAINT fk_internship_skills_internship
        FOREIGN KEY (internship_id) REFERENCES internships (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

ALTER TABLE internships
    MODIFY COLUMN description VARCHAR(4000) NOT NULL;

ALTER TABLE applications
    MODIFY COLUMN cover_letter VARCHAR(4000) NULL;

ALTER TABLE notifications
    MODIFY COLUMN body VARCHAR(2000) NOT NULL;

CREATE INDEX idx_applications_company_status
    ON applications (internship_id, status);
