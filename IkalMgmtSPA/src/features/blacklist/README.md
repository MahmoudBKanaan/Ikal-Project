# Blacklist cases (IFM-16)

`/customers/blacklist` is the exact-scope case queue. Detail and draft editor
routes are `/customers/blacklist/:caseId` and
`/customers/blacklist/:caseId/edit` (create: `/customers/blacklist/new`).

Cases are never a boolean flag. Each record shows scope, reason code, evidence,
validity window, lifecycle state, and reviewer. Draft, activate, expire, and
restore require a non-blank reason and consequence confirmation. Ordering is
blocked only while a case is `ACTIVE` in the same exact scope; restoration
returns eligibility for that scope only.

Reads are keyed by company, legal entity, brand, outlet, kitchen, and the
selected exact scope. Case payloads stay in memory and clear on logout or
scope change.

| Surface                     | Permission         | Backend                                                              |
| --------------------------- | ------------------ | -------------------------------------------------------------------- |
| Queue                       | `blacklist.manage` | `GET /api/v1/blacklist-cases`                                        |
| Create/update draft         | `blacklist.manage` | `POST /api/v1/blacklist-cases`, `PATCH /api/v1/blacklist-cases/{id}` |
| Activate / expire / restore | `blacklist.manage` | `/activate`, `/expire`, `/restore`                                   |
