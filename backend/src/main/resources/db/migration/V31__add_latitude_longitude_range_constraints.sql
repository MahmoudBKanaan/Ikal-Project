-- =============================================================================
-- V31 — Add database constraints for latitude and longitude ranges
--
-- Authority: SKB v3 §18.4 (Outlet), §22.2 (CustomerAddress), §34 database integrity.
--
-- Rule (WGS-84 style bounds):
--   latitude  : NULL or BETWEEN -90  AND  90
--   longitude : NULL or BETWEEN -180 AND 180
--
-- Columns are nullable (location optional). Blank/absent coordinates are allowed;
-- out-of-range values are rejected at the database boundary.
--
-- Current tables with geo columns: outlets (first introduced in V23 with the same
-- CHECKs). This migration is idempotent ensure + documentation so the rule is an
-- explicit SKB repair item, not only table-inline history.
--
-- Future tables (e.g. customer_addresses) MUST add the same named pattern:
--   ck_<table>_latitude_range / ck_<table>_longitude_range
-- =============================================================================

-- outlets.latitude
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_latitude_range'
    ) THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_latitude_range
                CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90);
    END IF;
END $$;

-- outlets.longitude
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_longitude_range'
    ) THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_longitude_range
                CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);
    END IF;
END $$;

COMMENT ON CONSTRAINT ck_outlets_latitude_range ON outlets IS
    'SKB v3: Add database constraints for latitude and longitude ranges (latitude -90..90, nullable).';
COMMENT ON CONSTRAINT ck_outlets_longitude_range ON outlets IS
    'SKB v3: Add database constraints for latitude and longitude ranges (longitude -180..180, nullable).';

COMMENT ON COLUMN outlets.latitude IS
    'WGS-84 latitude degrees; nullable. CHECK ck_outlets_latitude_range: NULL or -90..90.';
COMMENT ON COLUMN outlets.longitude IS
    'WGS-84 longitude degrees; nullable. CHECK ck_outlets_longitude_range: NULL or -180..180.';
