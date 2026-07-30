-- Customer-visible complaint reply notification; reply body is intentionally not duplicated.
INSERT INTO notification_templates (
    code, title_en, title_ar, body_en, body_ar, channel, status
) VALUES (
    'COMPLAINT_REPLY_IN_APP',
    'New reply to your complaint',
    'رد جديد على شكواك',
    'There is a new reply to complaint {{complaintId}}.',
    'يوجد رد جديد على الشكوى {{complaintId}}.',
    'IN_APP', 'ACTIVE'
)
ON CONFLICT (code) DO NOTHING;
