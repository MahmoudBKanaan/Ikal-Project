-- V235 is already applied in local development databases. Keep it immutable
-- and align the command receipt fingerprint with the JPA String mapping.
ALTER TABLE attendance_command_receipts
    ALTER COLUMN fingerprint TYPE VARCHAR(64);
