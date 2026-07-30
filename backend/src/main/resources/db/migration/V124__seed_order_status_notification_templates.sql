-- Useful customer-visible order milestones; routing-only states remain internal.
INSERT INTO notification_templates (
    code, title_en, title_ar, body_en, body_ar, channel, status
) VALUES
    (
        'ORDER_PREPARING_IN_APP',
        'Your order is being prepared',
        'طلبك قيد التحضير',
        'Order {{orderId}} is now being prepared.',
        'طلبك {{orderId}} قيد التحضير الآن.',
        'IN_APP', 'ACTIVE'
    ),
    (
        'ORDER_READY_IN_APP',
        'Your order is ready',
        'طلبك جاهز',
        'Order {{orderId}} is ready.',
        'طلبك {{orderId}} جاهز.',
        'IN_APP', 'ACTIVE'
    ),
    (
        'ORDER_COMPLETED_IN_APP',
        'Your order is complete',
        'اكتمل طلبك',
        'Order {{orderId}} has been completed.',
        'اكتمل طلبك {{orderId}}.',
        'IN_APP', 'ACTIVE'
    )
ON CONFLICT (code) DO NOTHING;
