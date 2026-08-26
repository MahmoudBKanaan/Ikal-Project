ALTER TABLE report_exports
    ADD COLUMN request_fingerprint VARCHAR(64);

UPDATE report_exports
SET request_fingerprint = repeat('0', 64)
WHERE request_fingerprint IS NULL;

ALTER TABLE report_exports
    ALTER COLUMN request_fingerprint SET NOT NULL;

ALTER TABLE report_exports
    ADD CONSTRAINT ck_report_export_request_fingerprint
        CHECK (request_fingerprint ~ '^[a-f0-9]{64}$');

UPDATE report_definitions SET catalogue = 'commercial', permission_code = 'orders.order.read'
WHERE code = 'orders';
UPDATE report_definitions SET catalogue = 'operational', permission_code = 'complaint.read'
WHERE code = 'complaints';
UPDATE report_definitions SET catalogue = 'hr', permission_code = 'recruitment.application.read'
WHERE code = 'recruitment';
UPDATE report_definitions SET catalogue = 'hr', permission_code = 'hr.employee.read'
WHERE code = 'hr';
UPDATE report_definitions SET catalogue = 'operational', permission_code = 'audit.security.read'
WHERE code = 'security';
UPDATE report_definitions SET catalogue = 'inventory', permission_code = 'inventory.read'
WHERE code = 'inventory';
UPDATE report_definitions SET catalogue = 'finance', permission_code = 'accounting.read'
WHERE code = 'finance';
