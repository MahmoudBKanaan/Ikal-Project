-- The information page exposes the loyalty guide as versioned backend content.
ALTER TABLE legal_documents
    DROP CONSTRAINT ck_legal_documents_type_valid;

ALTER TABLE legal_documents
    ADD CONSTRAINT ck_legal_documents_type_valid CHECK (type IN (
        'PRIVACY_POLICY', 'TERMS_AND_CONDITIONS', 'COOKIE_POLICY',
        'LOYALTY_PROGRAM', 'APPLICANT_PRIVACY_NOTICE', 'CUSTOMER_PRIVACY_NOTICE',
        'EMPLOYEE_PRIVACY_NOTICE', 'REFUND_POLICY', 'DELIVERY_POLICY'
    ));
