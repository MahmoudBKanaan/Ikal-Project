# CONTRACT-NOTE-001: Public SPA KB vs Running Backend Mismatches

- Status: Open / Coding constraints
- Action: C-015
- Recorded date: 2026-08-01
- Owners: Backend/API Owner and Frontend Lead
- Rule: Frontend code must not invent, alias, suppress, or privately compensate for these mismatches. Close each item through an approved contract/seed/config decision and corresponding tests.

| ID | KB/conceptual expectation | Actual backend/dev behavior | Frontend rule | Required resolution |
|---|---|---|---|---|
| M-001 | Release OpenAPI and operation IDs govern exact client | Public OpenAPI group returns HTTP 500; no generated artifact exists | Do not generate/freeze client from guesses | Fix generation, capture artifact/checksum/operation IDs |
| M-002 | Public SPA localhost browser access | YAML now lists localhost and 127.0.0.1 on port 6001; runtime verification is pending | Do not proxy around CORS as acceptance evidence | Restart with controlled origins and verify preflight |
| M-003 | Home page available through canonical Home projection | Generic `/pages/{slug}` only; dev publishes `dev-home`, while `/pages/home` returns 404 | Do not hard-code `dev-home` as product slug | Freeze canonical slug/type mapping and reseed |
| M-004 | About page is a retained route | Dev has `dev-about` in DRAFT; canonical `/pages/about` returns 404 | Show unavailable during integration; no mock production content | Publish fake canonical dev content |
| M-005 | Services page retained | No dev page row/canonical slug | No invented service content | Freeze slug and seed/publish fake data |
| M-006 | Contact page content plus write contract | Write exists; no canonical Contact page record; topic UI has no backend topic schema | Keep content unavailable and do not invent topic codes | Seed page and decide subject mapping vs topic enum |
| M-007 | FAQ published projection/search | Active FAQ rows exist but no public FAQ endpoint and page response does not include them | Do not query management tables/routes or embed answers | Add dedicated public FAQ projection or approved page blocks |
| M-008 | Home banner source is authoritative | No separate banner public endpoint; page response exposes only active content blocks | Do not call an invented banner path | Approve banner-as-block projection or add endpoint |
| M-009 | Brand Detail may show authoritative location/hours | No public outlet/hours contract | Omit section | Add approved public contract before activation |
| M-010 | Careers filters, paging, and state align to public contract | Actual list accepts only optional `query` and returns raw list | Implement only supported query; do not assume page metadata | Extend public contract or narrow acceptance criteria |
| M-011 | Common conceptual `ApiError.details` is flexible structured detail | Actual `details` is `List<String>` plus separate `fieldErrors` list | Type client to actual code/generated schema | Reflect actual shape in fixed OpenAPI |
| M-012 | Exact legal/privacy artifacts for retained routes and forms | Privacy type exists/published; Terms draft; Cookie absent; Applicant notice absent; no Contact notice enum | Block dependent consent; never substitute Customer notice for Contact | Add/publish approved fake dev records and decide Contact notice type |
| M-013 | Contact topics are authoritative options | Request has optional free-text `subject`; no topic field/enum | No invented topic codes | Approve subject-label mapping or add enum |
| M-014 | CV direct-upload grant works locally | MinIO profile, private bucket initialization, CORS, and dev signer/metadata adapter are implemented and compile; full API E2E awaits scanner work | Use backend-issued signed URLs only | Storage mismatch resolved by `INFRA-001`; retain route gate until upload API E2E passes |
| M-015 | Scan-gated CV sequence exposes progress and clean status | Deterministic dev scanner now returns clean/pending/rejected/failure state on completion; no anonymous polling operation exists | Render actual completion state; do not invent later transitions | Scanner adapter resolved by `INFRA-002`; polling remains a contract gap only if asynchronous UX is retained |
| M-016 | Job Application includes CV workflow | Backend request allows `cvFileId=null` | Do not omit CV merely to make E2E pass | Align DTO/contract or explicitly approve optional CV change |
| M-017 | Retained legal paths use stable type contract | Actual values are enum names such as `TERMS_AND_CONDITIONS`; route path remains generic `{type}` | Use only frozen actual values after OpenAPI repair | Record exact types in generated contract/tests |
| M-018 | Production-write blockers differ from local dev adapters | Dev CAPTCHA fallback may mark challenge not required | Display/record as dev-only; never imply production anti-abuse readiness | Keep profile banner/evidence and production gates separate |

## Closure requirements

An item closes only when its backend/config/seed decision is controlled, relevant OpenAPI or contract note is updated, route traceability is reconciled, and real local API tests pass from a clean clone.
