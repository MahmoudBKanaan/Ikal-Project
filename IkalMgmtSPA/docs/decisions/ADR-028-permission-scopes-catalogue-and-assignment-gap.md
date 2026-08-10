# ADR-028: Permission Scopes catalogue and assignment gap

## Status

Proposed.

## Context

The backend implements a company-authorized scope catalogue at
`GET /api/v1/security/scopes` and user scope assignment at
`POST /api/v1/security/users/{userId}/scopes`. The catalogue returns an access-scope
ID, company ID, server scope type, target ID, and bilingual labels.

It does not expose hierarchy relationships, target-user assignments, role-scoped
assignments, removal, effective-access preview, conflict projection, or a dedicated
audited-save result. The frontend must not infer these security semantics.

## Decision

Register private lazy `/security/scopes` and use a strict page-specific catalogue
adapter. Keep `security.scope.read`, `security.scope.manage`, and
`security.user.read` as independent usability guards, with backend authorization
final. Key reads by company, legal entity, brand, outlet, and kitchen.

Keep `scopesManagement` disabled and omit navigation until the frozen OpenAPI,
session bootstrap, assignment/removal policy, hierarchy projection, and effective
access contract are approved.

The verified add-assignment operation may use a disconnected no-retry adapter. It
requires company match, audit acknowledgement, and separate acknowledgement for
`IKAL_COMPANY` broadening. Success invalidates all scoped data/navigation and reloads
the session. Service-only removal methods are not HTTP contracts.

## Consequences

The responsive bilingual catalogue foundation and safe failure states can be tested.
The UI cannot claim a hierarchical assignment editor, role selector, removal,
effective-access preview, or audited save until backend contracts exist.
