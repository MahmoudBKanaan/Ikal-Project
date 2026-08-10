# IFM-BE-018: Public Content complete management contracts

Status: BLOCKED by P0D-010 and API-001.

Publish frozen OpenAPI for existing operations and add approved list/detail/reorder,
protected preview, publish/unpublish, version-note, legal-document versioning, and cache
invalidation behavior. Preserve independent `content.manage`,
`content.contact_message.read`, and `file.manage` permissions and define exact scope.

Protected preview must require an internal authenticated session and must never expose
drafts through `/api/v1/public/**`. Publish/unpublish must return immutable publication
and audit references. Reorder must be server-validated and conflict-safe. Version notes
and legal-document versions require explicit validation and history.
