-- Star-only ratings have no comment text to moderate, so they are accepted immediately.
UPDATE customer_ratings
SET status = 'APPROVED',
    updated_at = now()
WHERE deleted_at IS NULL
  AND status = 'PENDING_MODERATION'
  AND comment IS NULL;
