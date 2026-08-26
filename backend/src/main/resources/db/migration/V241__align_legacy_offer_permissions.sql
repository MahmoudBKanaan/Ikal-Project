-- The Management SPA and promotion API use the canonical promotion permissions.
-- Preserve access for existing roles that were granted the retired marketing
-- campaign permissions before the dedicated promotion workflow was activated.
INSERT INTO role_permissions (role_id, permission_id)
SELECT DISTINCT role_permission.role_id, canonical.id
FROM role_permissions role_permission
JOIN permissions legacy ON legacy.id = role_permission.permission_id
JOIN permissions canonical ON canonical.code = CASE legacy.code
    WHEN 'marketing.campaign.read' THEN 'promotion.read'
    WHEN 'marketing.campaign.manage' THEN 'promotion.manage'
END
WHERE role_permission.deleted_at IS NULL
  AND legacy.code IN ('marketing.campaign.read', 'marketing.campaign.manage')
  AND legacy.deleted_at IS NULL
  AND canonical.deleted_at IS NULL
ON CONFLICT (role_id, permission_id) DO NOTHING;
