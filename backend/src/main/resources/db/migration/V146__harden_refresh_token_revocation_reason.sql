-- SKB v3 section 9.5: a revoked refresh token must carry a nonblank reason.
-- Add an explicit NULL guard without editing or dropping historical constraints.
ALTER TABLE refresh_tokens
    ADD CONSTRAINT ck_refresh_tokens_revocation_reason_required CHECK (
        (revoked_at IS NULL AND revocation_reason IS NULL)
        OR (revoked_at IS NOT NULL
            AND revocation_reason IS NOT NULL
            AND btrim(revocation_reason) <> '')
    );
