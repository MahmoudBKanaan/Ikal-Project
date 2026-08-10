# IFM-BE-026 — Applications queue projection

## Status

BLOCKED / unassigned.

Provide a privacy-minimal server-paginated queue with bounded page size, stable sort,
approved search, job/status filters, masked contacts, CV availability/safe scan
state, and totals using the same company predicate.

Rows must not require applicant detail or expose CV IDs, cover letters, storage keys,
or signed URLs. Scan state must come from the File module without provider details.

Acceptance requires frozen OpenAPI, bilingual data, safe denial, cross-company IDs,
pagination bounds, stable sorting, masking, scan states, signed-URL non-persistence,
load testing, privacy review and integration tests.
