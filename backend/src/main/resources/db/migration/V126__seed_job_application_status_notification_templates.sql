-- Candidate-visible recruitment outcomes. Internal review and withdrawal remain silent.
INSERT INTO notification_templates (
    code, title_en, title_ar, body_en, body_ar, channel, status
) VALUES
    ('JOB_APPLICATION_SHORTLISTED_EMAIL', 'Application shortlisted', 'تم ترشيح طلبك',
     'Application {{applicationId}} has been shortlisted.', 'تم ترشيح طلب التوظيف {{applicationId}}.', 'EMAIL', 'ACTIVE'),
    ('JOB_APPLICATION_INTERVIEW_EMAIL', 'Interview update', 'تحديث المقابلة',
     'Application {{applicationId}} has an interview update.', 'يوجد تحديث مقابلة لطلب التوظيف {{applicationId}}.', 'EMAIL', 'ACTIVE'),
    ('JOB_APPLICATION_ACCEPTED_EMAIL', 'Application accepted', 'تم قبول طلبك',
     'Application {{applicationId}} has been accepted.', 'تم قبول طلب التوظيف {{applicationId}}.', 'EMAIL', 'ACTIVE'),
    ('JOB_APPLICATION_REJECTED_EMAIL', 'Application update', 'تحديث طلب التوظيف',
     'Application {{applicationId}} was not selected.', 'لم يتم اختيار طلب التوظيف {{applicationId}}.', 'EMAIL', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;
