-- SKB v3 §29.1: optional aggregator channels start inactive until their integration is enabled.
-- Conflict reconciliation deliberately preserves status so an enabled integration remains active.
INSERT INTO sales_channels (id, code, name_en, name_ar, type, status)
VALUES
    ('00000000-0000-0000-0000-000000000306', 'HUNGERSTATION', 'HungerStation', 'هنقرستيشن', 'PLATFORM', 'INACTIVE'),
    ('00000000-0000-0000-0000-000000000307', 'JAHEZ', 'Jahez', 'جاهز', 'PLATFORM', 'INACTIVE')
ON CONFLICT (code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    type = EXCLUDED.type,
    updated_at = now();
