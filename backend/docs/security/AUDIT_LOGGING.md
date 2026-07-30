# Audit Logging

This document defines the SKB v3 audit logging contract for the Ikal backend. Audit
records provide an accountable history of sensitive business actions. They do not
replace application diagnostics, metrics, or security-event monitoring.

## Core rules

- Every sensitive action creates an audit event.
- Every suspicious action creates a security event.
- Audit events are append-only: application and database code must not update,
  delete, or truncate them.
- Security events are append-only except for their resolution marker.
- Services own audit creation. Controllers must not implement business audit rules.
- The audit write belongs to the same trusted service boundary as the action. A
  successful sensitive mutation must not silently omit its audit event.
- Audit payloads must never contain secrets or unnecessary sensitive data.
- Audit viewers require authentication, explicit permission, and applicable scope.

## Audit events and security events

Use an `AuditEvent` for an authorized sensitive read, mutation, state transition,
export, or privileged administrative action. Use a `SecurityEvent` for suspicious or
denied activity that requires risk review, such as login abuse, OTP abuse, permission
denial on a sensitive endpoint, public API abuse, or repeated malicious input.

An authorization denial may produce a security event and, where the denied operation
is sensitive, an audit event. Do not treat a routine validation failure as a completed
business action: record it only when a security or compliance rule requires it.

## Audit event schema

`audit_events` stores:

| Field | Meaning |
| --- | --- |
| `id` | Immutable event UUID |
| `ikal_company_id` | Company boundary, when known |
| `legal_entity_id` | Legal-entity scope, when applicable |
| `brand_id` | Brand scope, when applicable |
| `actor_user_id` | Authenticated user responsible for the action; nullable for trusted system/public flows |
| `action` | Stable machine-readable action name |
| `resource_type` | Stable resource category |
| `resource_id` | Affected resource UUID, when one exists |
| `ip_address` | Request client address resolved through trusted proxy rules |
| `user_agent` | Request user agent |
| `request_id` | Correlation UUID for the originating request |
| `details_json` | Minimal, structured, redacted metadata |
| `created_at` | Server-generated event time |

The request context supplies actor and request metadata when available. Background
workers must pass the correct business scope and correlation context explicitly when
there is no HTTP request.

## Action naming

Action names are stable identifiers for filtering and operational review. Use
lowercase `snake_case`, describe the completed or observed action, and avoid localized
display text. Examples include `order_cancelled`, `payment_status_changed`,
`complaint_closed`, `employee_sensitive_data_read`, `role_assigned`, and
`sensitive_file_downloaded`.

Do not encode a resource UUID, user-entered value, or secret into an action name. Put
safe identifiers in their dedicated columns and safe metadata in `details_json`.

## Actions that must be audited

SKB v3 requires coverage for at least:

- user creation, update, disablement, role assignment, and scope assignment;
- CEO broad-scope access and sensitive permission denials;
- menu price and availability changes;
- order status transitions, cancellation, and refund requests/actions;
- payment status changes and refund actions;
- complaint replies and closure;
- job application status changes;
- employee sensitive-data reads and updates;
- sensitive file and employee-document downloads;
- public content publication and legal-document changes;
- bulk exports and audit/security-log reads;
- other sensitive operations identified by module policy.

Login failures, suspicious login, OTP abuse, and other suspicious behavior belong in
`security_events`, even when an audit event is also appropriate.

## Safe details

`details_json` must be a JSON object containing only the minimum metadata needed to
explain the action. Prefer state names, safe reason codes, changed-field names, counts,
and non-sensitive references. Do not copy request/response bodies or entity snapshots.

Never log passwords, password hashes, OTPs, access/refresh/reset tokens, cookies,
authorization headers, API keys, secret references, private keys, raw payment data,
card numbers, CVV, bank details, salaries, national identifiers, contact PII, CV or
document content, file bytes, or OCR/extracted text.

`AuditDetailsMasker` recursively redacts known sensitive keys before persistence, but
masking is a defense in depth. Producers remain responsible for data minimization and
must not intentionally submit sensitive payloads.

## Service implementation pattern

Domain/application services call the typed `AuditService` method that matches the
operation after authorization and business validation. A generic `AuditCommand` is
acceptable only when no typed operation exists. It must contain the resolved company,
legal-entity and brand scope, actor, stable action/resource identifiers, and minimal
safe details.

Audit creation should occur in the transaction that commits a synchronous sensitive
mutation. Asynchronous integration boundaries should also emit an outbox event; the
outbox is delivery infrastructure and does not replace the business audit record.
Controllers may trigger auditing only for transport-owned concerns, such as recording
a protected audit-log read, and must delegate that work to `AuditService`.

## Immutability and retention

Application mappings mark audit columns non-updatable. PostgreSQL triggers reject
`UPDATE`, `DELETE`, and `TRUNCATE` on `audit_events`. Security-event core fields are
immutable; only `resolved_at` and `resolved_by` may be set through the authorized
resolution workflow.

Audit and security events must be retained according to operational and Saudi legal
needs. A future retention policy must use an approved archival/compliance process; it
must not introduce ordinary application deletion endpoints or bypass append-only
controls. Production database edits require the approved emergency procedure.

## Reading audit data

The management API exposes:

| Endpoint | Permission | Purpose |
| --- | --- | --- |
| `GET /api/v1/audit/events` | `audit.read` | Filtered, paginated audit list |
| `POST /api/v1/audit/events/search` | `audit.read` | Structured audit search |
| `GET /api/v1/audit/events/{id}` | `audit.read` | Company-scoped event details |
| `GET /api/v1/audit/security-events` | `audit.security.read` | Filtered security-event list |
| `POST /api/v1/audit/security-events/search` | `audit.security.read` | Structured security-event search |
| `POST /api/v1/audit/security-events/{id}/resolve` | `audit.security_event.resolve` | Mark a security event resolved |

Queries are deny-by-default and constrained to the current Ikal company. Legal-entity
and brand filters require their matching scopes. Results are ordered newest first,
bounded by the platform page-size policy, and audit/security-log reads are themselves
audited. API responses must never expose more sensitive detail than the viewer's
permission permits.

## Operational use

Use `request_id` to correlate an audit entry with request logs and security events.
Application logs may reference the audit event ID, action, request ID, and safe scope
identifiers, but must not duplicate `details_json` blindly. Monitoring should alert on
high-risk security events, repeated permission denials, append-only trigger failures,
and audit persistence failures.

Audit storage failure for a required action is not a harmless logging failure. The
operation must fail or roll back unless an explicitly designed durable recovery path
preserves both business truth and the required audit record.

## Verification checklist

Tests for each sensitive operation should prove:

1. the successful service action creates exactly the expected audit event;
2. the event identifies actor, action, resource, scope, and request when available;
3. details are valid JSON, minimal, and sensitive keys are redacted;
4. rejected validation/state transitions do not claim a successful action;
5. sensitive permission denial creates the required security/audit signal;
6. audit searches require authentication, permission, and correct scopes;
7. cross-company, cross-legal-entity, and cross-brand reads are denied;
8. audit-log reads are audited;
9. database migration tests reject update, delete, and truncate;
10. only the authorized security-event resolution fields can change.

