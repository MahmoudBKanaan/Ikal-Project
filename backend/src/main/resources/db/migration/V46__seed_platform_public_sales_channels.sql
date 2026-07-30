-- SKB v3 §29.1: controlled public channels; aggregator channels are configured separately.
INSERT INTO sales_channels (id, code, name_en, name_ar, type, status)
VALUES
    ('00000000-0000-0000-0000-000000000301', 'IKAL_APP', 'Ikal App', 'تطبيق إكال', 'PUBLIC', 'ACTIVE'),
    ('00000000-0000-0000-0000-000000000302', 'IN_BRANCH', 'In Branch', 'داخل الفرع', 'PUBLIC', 'ACTIVE'),
    ('00000000-0000-0000-0000-000000000303', 'DRIVE_THROUGH', 'Drive Through', 'الطلب من السيارة', 'PUBLIC', 'ACTIVE'),
    ('00000000-0000-0000-0000-000000000304', 'PHONE', 'Phone', 'الهاتف', 'PUBLIC', 'ACTIVE'),
    ('00000000-0000-0000-0000-000000000305', 'WHATSAPP', 'WhatsApp', 'واتساب', 'PUBLIC', 'ACTIVE')
ON CONFLICT (code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    type = EXCLUDED.type,
    status = EXCLUDED.status,
    updated_at = now();
