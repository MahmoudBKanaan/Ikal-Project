-- =============================================================================
-- V39 — Add UUID primary keys for all new tables
--
-- Authority: SKB v3 §34.2 IDs ("Use UUID primary keys"); DATABASE_CONSTRAINTS_STRATEGY;
--            DATABASE_NAMING_STANDARDS; BaseEntity @Id GenerationType.UUID.
--
-- Rule (mandatory for every new entity / event table):
--   id UUID PRIMARY KEY DEFAULT uuid_generate_v4()
--
-- Forbidden for public/entity IDs:
--   sequential numeric identity / autoincrement integer primary keys
--
-- Current schema (V1–V38): all CREATE TABLE statements already use UUID PKs.
-- This migration is the explicit SKB policy artifact: ensure uuid-ossp remains
-- available and document the rule for agents adding future tables.
--
-- Optional named constraint form (equivalent):
--   id UUID NOT NULL DEFAULT uuid_generate_v4(),
--   CONSTRAINT pk_<table> PRIMARY KEY (id)
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

COMMENT ON EXTENSION "uuid-ossp" IS
    'SKB v3: Add UUID primary keys for all new tables — uuid_generate_v4() default for id PK columns.';
