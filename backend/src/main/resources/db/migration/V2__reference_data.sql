-- Reference data for verification (Phase 2 uses these definitions).

INSERT IGNORE INTO document_types (code, owner_type, name, description, is_required, is_active) VALUES
    ('STUDENT_ENDORSEMENT', 'STUDENT', 'Endorsement Letter', 'Signed endorsement from the OJT coordinator.', b'1', b'1'),
    ('STUDENT_PARENT_CONSENT', 'STUDENT', 'Parent Consent Form', 'Guardian consent for off-campus OJT.', b'1', b'1'),
    ('STUDENT_WAIVER', 'STUDENT', 'Waiver Form', 'Student waiver and acknowledgement.', b'1', b'1'),
    ('STUDENT_MEDICAL', 'STUDENT', 'Medical Certificate', 'Proof of fitness for OJT.', b'1', b'1'),
    ('STUDENT_RESUME', 'STUDENT', 'Resume / CV', 'Updated resume for company review.', b'1', b'1'),
    ('COMPANY_MOA', 'COMPANY', 'Memorandum of Agreement', 'Signed school-company agreement.', b'1', b'1'),
    ('COMPANY_PERMIT', 'COMPANY', 'Business Permit', 'Proof of legal operation.', b'1', b'1'),
    ('COMPANY_ACCREDITATION', 'COMPANY', 'Accreditation Letter', 'School accreditation document.', b'1', b'1'),
    ('COMPANY_TRAINING_PLAN', 'COMPANY', 'Training Plan', 'Supervision and training schedule.', b'1', b'1');
