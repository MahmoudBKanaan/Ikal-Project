# IFM-BE-017: Complaints OpenAPI and workflow completion

Status: BLOCKED by P0D-013.

Publish frozen OpenAPI for management search, detail, reply, and close with operation
IDs, envelopes, pagination, filters, brand scope, permissions, errors, audit references,
constraints, and bilingual fixtures. Add assign/resolve/reject only if approved.

Current gaps: priority is not modeled; order ID is not a search filter; the summary
returns full description instead of a privacy-safe snippet; and no reply-thread read
endpoint exists. Publish assign/resolve/reject only if P0D-013 retains those actions.
The existing summary exposes no immutable status-history entries. Add a server-owned,
auditable history projection before SCR-20-024 can be completed.
