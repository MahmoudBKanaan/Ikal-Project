CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE edrak_companies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    country_code VARCHAR(2) NOT NULL,
    timezone VARCHAR(80) NOT NULL,
    default_currency VARCHAR(3) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE brands (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    edrak_company_id UUID NOT NULL REFERENCES edrak_companies(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    brand_code VARCHAR(50) NOT NULL UNIQUE,
    brand_type VARCHAR(50) NOT NULL,
    positioning VARCHAR(50),
    description_en TEXT,
    description_ar TEXT,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE legal_entities (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    edrak_company_id UUID NOT NULL REFERENCES edrak_companies(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    legal_name_en VARCHAR(255) NOT NULL,
    legal_name_ar VARCHAR(255),
    commercial_registration_number VARCHAR(80) NOT NULL,
    vat_registration_number VARCHAR(80),
    national_address TEXT,
    country_code VARCHAR(2) NOT NULL,
    city VARCHAR(120),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

