# IFM P0 Product and Architecture Decision Gates

> **HISTORICAL (scope claims) — not current implementation scope.**
>
> P0D-006 and P0D-007, and any other row that treats a v3.1 capability as post-MVP or
> out of IFM, are historical. Knowledge Base **v3.1** is the sole implementation
> scope. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and
> [ADR-049](ADR-049-adopt-kb-v3-1.md).
>
> Unresolved _product/security architecture_ gates (viewport, browser, production
> session, MFA) remain open decisions. They do not restore the old MVP/post-MVP split.

## Approval policy

This register records unresolved P0 decisions without inventing product, security,
browser, legal, or authorization policy. A blocked item becomes approved only through
a dated ADR naming the accountable decision owner and reviewer, the selected option,
evidence, consequences, and rollout impact.

Backend security and authorization constraints cited below are mandatory unless an
approved cross-system ADR changes the backend and frontend together.

## P0D-002: Responsive viewport policy

**Status:** BLOCKED — approval required  
**Depends on:** DEC-001, P0D-001

Approve and record:

- named desktop, tablet, compact-desktop, and mobile viewport classes;
- exact breakpoint tokens and the minimum supported CSS viewport width/height;
- behavior at zoom and between named breakpoints;
- whether compact mode is automatic, user-selectable, or both;
- expanded, compact, collapsed, temporary-overlay, and mobile navigation behavior;
- persistence and scope of a user navigation preference;
- responsive behavior for tables, boards, charts, filter panels, dialogs, and
  multi-column forms;
- touch, pointer, keyboard, focus, reduced-motion, RTL/LTR, and safe-area behavior;
- the supported viewport/zoom test matrix.

Until approved, implementation may use fluid structural prototypes but must not freeze
breakpoint values or claim responsive acceptance.

## P0D-003: Supported browser policy

**Status:** BLOCKED — approval required

Approve a release-relative enterprise policy for Chrome, Edge, Safari, and Firefox,
including:

- supported desktop and mobile browser families;
- minimum versions or a documented “current plus N previous stable releases” rule;
- treatment of enterprise extended-stable/ESR channels;
- operating-system dependencies, especially Safari/WebKit;
- managed-browser settings, private mode, cookie restrictions, tracking prevention,
  pop-up/download controls, and third-party identity behavior;
- required polyfills and the policy for unsupported browsers;
- browser/version evidence captured for every release candidate.

Exact “current” version numbers must be verified from official vendor release sources
when this decision is approved and again at release. They are not frozen from memory in
this document.

## P0D-004: Browser session architecture

**Status:** ACCEPTED FOR LOCAL/DEV ONLY — production remains blocked  
**Backend constraints:** `docs/security/AUTHENTICATION.md`

[ADR-048](ADR-048-local-development-authentication.md) selects the backend
`LOCAL_PASSWORD` plus server-side cookie-session flow for isolated local/development
use. The SPA explicitly rejects that mode in staging/production. The remaining
requirements below apply to the future production browser architecture and remain a
release blocker; this development decision is not a production waiver.

The backend currently defines bearer JWT stateless operation as the default. Refresh
credentials are opaque high-value secrets, stored hashed by the backend, rotated on
successful refresh, and revoked on logout, password reset, account disablement, or
security response. Cookie sessions are a deployment architecture choice rather than a
client toggle; enabling them requires CSRF protection and secure cookie policy.

Approve one end-to-end browser architecture that specifies:

- access-token delivery, in-memory placement, lifetime, renewal, and exposure controls;
- refresh-token delivery and transport mechanism;
- whether browser authentication uses explicit bearer credentials, secure HttpOnly
  cookies, or an approved backend-for-frontend design;
- CSRF model and protections for every credential mode;
- refresh concurrency, rotation-race, replay, timeout, offline, and unknown-outcome
  behavior;
- logout under normal, expired, offline, disabled-account, and revoked-session states;
- revocation propagation and cache/sensitive-view clearing;
- concurrent-session limits, session listing, remote revocation, and device metadata;
- multi-tab coordination without persistent sensitive data leakage;
- CSP, CORS, SameSite, Secure, HttpOnly, origin, and redirect requirements.

The SPA must not place refresh credentials in persistent browser storage or choose a
token mechanism before this ADR is approved.

## P0D-005: Privileged MFA and step-up policy

**Status:** BLOCKED — security/product approval required  
**Depends on:** P0D-004

The backend requires MFA for privileged internal users and does not trust a
client-supplied MFA assertion. Approve:

- supported enrollment, challenge, recovery, reset, and administrative recovery flows;
- whether remember-device is prohibited or allowed, and if allowed, its binding,
  lifetime, revocation, risk signals, and audit behavior;
- absolute session lifetime, inactivity timeout, warning period, and lock-screen
  behavior;
- server/client responsibility for timeout and reauthentication;
- actions requiring step-up authentication and the freshness window for each risk tier;
- behavior after role/scope elevation, password reset, suspicious activity, device
  change, or session revocation;
- accessible bilingual recovery and failure UX without account enumeration;
- audit/security events and support procedures.

At minimum, role/permission/scope administration, sensitive exports/downloads,
security-event resolution, high-impact publication, and financial/order reversal
actions must be assessed for step-up; this list is a review set, not an invented final
policy.

## P0D-006: Offers Editor and Blacklist MVP scope

**Status:** HISTORICAL — implementation scope superseded by Knowledge Base v3.1 / ADR-049. Offers (IFM-12) and blacklist (IFM-16) are in local-dev scope. Remaining work is contract completeness, not a scope decision.

Current evidence:

- advanced coupons/offers are post-MVP; an “Offers Editor” cannot imply a functional
  advanced promotion engine during MVP;
- customer blacklist records are implemented backend capability, but inclusion of the
  management screen in MVP navigation and acceptance still requires approval.

Approve one outcome for each screen:

| Screen        | Allowed decision                                                                                                            |
| ------------- | --------------------------------------------------------------------------------------------------------------------------- |
| Offers Editor | Remove from MVP; or define a strictly bounded implemented MVP offer capability through an ADR and verified OpenAPI contract |
| Blacklist     | Keep in MVP with verified permissions/scope/audit/tests; or remove through an approved MVP scope decision                   |

Until approved, both screens remain absent from functional MVP navigation and remain
`BLOCKED` in the screen matrix.

## P0D-007: Confirmed post-MVP navigation

**Status:** HISTORICAL — implementation scope superseded by Knowledge Base v3.1 D-004 / ADR-049. The table below is retained as source evidence of the pre-v3.1 MVP split and is not a current exclusion list.  
**Authority (original):** Project knowledge base and backend post-MVP module boundaries

The following remain post-MVP and disabled for MVP:

| Capability/navigation                                             | Classification | Flag                    |
| ----------------------------------------------------------------- | -------------- | ----------------------- |
| Loyalty settings                                                  | Post-MVP       | `loyalty`               |
| Delivery board/orchestration                                      | Post-MVP       | `deliveryOrchestration` |
| Stores/storage locations and inventory                            | Post-MVP       | `inventory`             |
| Salary profiles and payroll                                       | Post-MVP       | `payroll`               |
| Advanced analytical reports, forecasting, and warehouse analytics | Post-MVP       | `advancedAnalytics`     |

Minimum operational reporting needed to run active MVP workflows may remain MVP only
when backed by implemented, scoped operations. It must not be expanded into advanced
analytics. Related disabled navigation follows
[MVP_FEATURE_FLAGS.md](../architecture/MVP_FEATURE_FLAGS.md) and is excluded from MVP
acceptance under DONE-007.

## P0D-008: Role, permission, scope, and bootstrap administrator

**Status:** BLOCKED — security governance approval required  
**Backend constraints:** `docs/security/PERMISSION_MODEL.md` and
`docs/security/ACCESS_SCOPES.md`

Existing mandatory semantics:

- authorization combines an active user, atomic permission, exact required scope,
  object state, field-sensitivity rules, MFA, and audit obligations;
- roles bundle permissions but do not imply scopes from their names;
- scopes are exact assignments unless a specific module policy explicitly validates an
  allowed parent candidate;
- supported core scopes include `IKAL_COMPANY`, `LEGAL_ENTITY`, `BRAND`, `OUTLET`,
  `KITCHEN`, and `SELF`;
- CEO broad business access is an audited exception and does not bypass sensitive,
  technical, state, or MFA rules;
- System Admin is technical and is not an automatic HR, customer, order, payment,
  payroll, or financial superuser;
- clients never manufacture permission codes or authoritative scopes.

Approval must provide:

- a role-to-permission catalogue and permission-to-scope/action matrix;
- high-risk permission classification and separation-of-duties conflicts;
- grant/delegation rules preventing an administrator from granting authority they
  cannot administer;
- step-up, reason capture, dual approval, notification, and audit requirements by risk;
- permission/scope change propagation and active-session revocation policy;
- the single minimum bootstrap administrator role/person/process;
- secure bootstrap credential delivery, mandatory first-login controls, MFA
  enrollment, rotation/recovery, expiry, disablement, and removal of temporary access;
- tests for cross-company, wrong-scope, inactive assignment, privilege escalation,
  CEO/System Admin boundaries, sensitive fields, and safe concealment.

No universal superuser or client-side authorization shortcut may be introduced to
solve bootstrap access.

## P0D-009: Operating data and scope hierarchy

**Status:** BLOCKED — business operating-data approval required  
**Depends on:** P0D-008

Confirmed constraints:

- the Ikal company is the tenant boundary;
- current brands are exactly SH’Hala, SHabab, CheesyPal, and Luqma;
- a legal entity may own multiple brands and a brand may have no legal entity;
- every orderable brand routes to a physical outlet, kitchen, or preparation location;
- scope inheritance is not automatic; a module may accept a parent scope only through
  an explicit, validated backend policy.

Approve a versioned operating-data register containing:

- company record and approved Arabic/English legal and display names;
- legal entities, registration identifiers, status, and exact brand relationships;
- brands, stable slugs/codes, status, and optional legal-entity ownership;
- outlets/branches, addresses, coordinates, timezone, hours, status, sales channels,
  fulfilment types, and brand/legal-entity relationships;
- kitchens/preparation locations, routing relationships, capabilities, and status;
- default and permitted company/legal-entity/brand/outlet/kitchen scope-selection
  behavior for each operator class;
- explicit parent-scope alternatives by resource/action;
- seed/import ownership, environment-specific fake data, activation dates, and change
  control.

Do not invent Arabic names, legal identifiers, addresses, routes, hours, or scope
inheritance. Until approved, selectors may be built only against backend-returned data
and cannot assume a fixed hierarchy.

## P0D-010: Content publication and legal-document policy

**Status:** BLOCKED — product/legal/operations approval required  
**Depends on:** P0D-005, P0D-008, P0D-009

Implemented backend constraints include permissioned content management, explicit page
publication, audited legal-document changes, immutable legal-document version
identifiers, and one current published legal-document version per type. Public APIs
return published projections rather than management drafts.

Approve:

- author, reviewer, publisher, legal approver, emergency publisher, and rollback/archive
  roles with separation-of-duties rules;
- which content types require single or dual approval and step-up authentication;
- preview security: authorization, draft identifiers, asset access, shareability,
  expiration, indexing prevention, and prevention of public cache contamination;
- page/content publish, schedule, unpublish, archive, restore, and emergency correction
  behavior supported by approved backend contracts;
- legal-document type/version naming, immutable-version workflow, effective date,
  replacement/archive rules, acceptance implications, and qualified legal approval;
- cache invalidation/purge ownership, propagation target, maximum expected staleness,
  failure/retry behavior, monitoring, and rollback;
- audit, notifications, evidence, and bilingual-content completeness requirements.

The SPA cannot simulate publication or cache invalidation locally. Unsupported workflow
states require a backend contract decision rather than a frontend-only status.

## P0D-011: Recruitment and applicant-data policy

**Status:** BLOCKED — recruitment/privacy/legal approval required  
**Depends on:** P0D-005, P0D-008, P0D-009

The implemented application status vocabulary is `SUBMITTED`, `UNDER_REVIEW`,
`SHORTLISTED`, `INTERVIEW`, `ACCEPTED`, `REJECTED`, and `WITHDRAWN`. Backend transitions,
permission/scope checks, sensitive reads, CV downloads, status changes, and required
audits remain authoritative.

Approve:

- allowed transition graph, transition owners, reasons, reopening/correction, and
  concurrency behavior;
- internal-note types, visibility, edit/delete policy, mention/notification behavior,
  and prohibition on inappropriate or unneeded sensitive content;
- separate permissions for masked list, sensitive detail, CV metadata, CV download,
  internal notes, status decisions, and export;
- CV scan state, download expiry, watermarking if required, local-download handling,
  and audit review;
- applicant message templates, languages, channels, consent, sender identity, retry,
  delivery evidence, opt-out applicability, and manual-contact fallback;
- retention periods and triggers for applications, CVs, notes, communications, audit
  evidence, withdrawals, rejections, and hired applicants;
- deletion/anonymization/legal-hold behavior validated for Saudi requirements.

No retention duration or communication provider is selected here.

## P0D-012: Employee lifecycle and termination policy

**Status:** BLOCKED — HR/security/legal approval required  
**Depends on:** P0D-005, P0D-008, P0D-009, P0D-011

The implemented basic employee statuses are `ACTIVE`, `ON_LEAVE`, `SUSPENDED`, and
`TERMINATED`; HR request statuses are `PENDING`, `APPROVED`, `REJECTED`, and
`CANCELLED`. Payroll remains post-MVP.

Approve:

- pre-hire, hired/active, leave, suspension, return, transfer, termination, correction,
  and rehire behavior, including any required backend states not currently implemented;
- recruitment-to-employee conversion ownership and duplicate/person matching;
- approval steps and separation of duties for hire, sensitive changes, suspension,
  termination, and rehire;
- exact timing and ordering of account creation, role/scope assignment, access
  activation, suspension, revocation, session termination, file access removal, and
  downstream notifications;
- mandatory versus optional documents by lifecycle event, validation, expiry,
  replacement, download permissions, and audit;
- termination reasons, effective date/time, pending-work handoff, asset/access
  checklist, emergency disablement, and correction/appeal;
- retention, legal hold, deletion/anonymization, and access rules for employee records,
  documents, requests, security events, and former employees.

The frontend must never delay required access disablement while waiting for a UI
workflow to finish.

## P0D-013: Complaint operations and retention policy

**Status:** BLOCKED — customer-service/product/legal approval required  
**Depends on:** P0D-008, P0D-009

Implemented categories are `FOOD_QUALITY`, `ORDER_ACCURACY`, `DELIVERY`, `SERVICE`,
`PAYMENT`, `REFUND`, and `OTHER`. Implemented states are `OPEN`, `IN_REVIEW`,
`WAITING_CUSTOMER`, `RESOLVED`, `REJECTED`, and `CLOSED`; the backend transition graph
is authoritative.

Approve:

- whether categories remain fixed or become managed reference data;
- priority/severity levels, defaulting, escalation, service targets, and alert
  thresholds;
- assignment queues, eligible assignees, brand/outlet scope, reassignment, ownership,
  absence, and unassigned-case behavior;
- staff/customer reply rules, attachments, visibility, editing, redaction, translation,
  and notification channels;
- required resolution and rejection reason catalogues, compensation/refund handoff,
  evidence, approval, and reopening behavior;
- distinction among resolved, rejected, and closed, including customer confirmation,
  auto-close timing, and correction;
- retention and deletion/anonymization rules for complaint text, attachments, replies,
  customer/order links, assignments, notifications, and audit evidence.

Client actions must call named backend transitions; the SPA cannot set an arbitrary
target state.

## P0D-014: Order operations and alert policy

**Status:** BLOCKED — operations/payment/product approval required  
**Depends on:** P0D-005, P0D-008, P0D-009

The backend order vocabulary is `DRAFT`, `PLACED`, `ACCEPTED`, `SENT_TO_KITCHEN`,
`PREPARING`, `READY`, `OUT_FOR_DELIVERY`, `COMPLETED`, `CANCELLED`,
`REFUND_REQUESTED`, and `REFUNDED`. Named commands enforce source state, permission,
scope, optimistic locking, history, audit, and idempotency where defined. Ordinary
cancellation is limited to `DRAFT`, `PLACED`, or `ACCEPTED`; refund processing is
separate and requires trusted provider verification.

Approve:

- operator roles and exact transition ownership by brand, outlet, kitchen, customer
  service, finance/payment, and platform channel;
- cancellation-reason catalogue, required notes/evidence, customer visibility,
  notification, approval thresholds, and post-production handling;
- which payment/refund amounts, provider references, failure reasons, and histories are
  visible to each role, with masking and export rules;
- refund request/initiation/approval/reconciliation responsibilities and step-up or
  dual-approval requirements;
- operational alert thresholds for unaccepted, unrouted, delayed preparation, delayed
  pickup/delivery, payment uncertainty, refund backlog, state conflict, integration
  failure, and outbox backlog;
- alert channels, recipients, acknowledgement, escalation, deduplication, quiet hours,
  dashboards, and evidence retention;
- offline/timeout/unknown-outcome UX and reconciliation responsibilities.

No frontend control may directly edit status, totals, prices, payment state, or refund
truth.

## P0D-015: Analytics, telemetry, and privacy policy

**Status:** BLOCKED — product/privacy/security approval required  
**Depends on:** P0D-003, P0D-004

Approve:

- production analytics, error-monitoring, performance, session-replay, logging, and
  tracing tools, including region, tenancy, subprocessors, contracts, and retention;
- a versioned event taxonomy with owner, purpose, lawful basis/consent requirement,
  schema, allowed properties, sampling, retention, and consumer for every event;
- consent behavior, opt-out/withdrawal, essential-versus-optional classification, and
  regional/privacy restrictions;
- environment separation and prohibition on production data in development tooling;
- access controls, audit, deletion, incident response, and vendor-disable procedures;
- telemetry health and schema-validation tests.

PII and secrets are prohibited in analytics and client telemetry, including names,
emails, phone numbers, addresses, CV/employee/customer/complaint content, national or
legal identifiers, tokens, cookies, authorization headers, signed URLs, payment data,
free-text notes, and raw API payloads. Internal database IDs should be excluded unless
an approved, purpose-limited pseudonymous identifier is documented.

Session replay remains disabled unless separately approved with masking proven before
capture; masking after collection is insufficient.

## P0D-016: Frontend error-support and escalation workflow

**Status:** BLOCKED — support/operations/security approval required  
**Depends on:** P0D-003, P0D-004, P0D-015

Approve:

- bilingual user-safe error categories and retry/recovery behavior;
- when to show a request/correlation ID, its label, copy action, lifetime, and
  prohibition on embedding sensitive context;
- official support contacts, staffed hours, languages, channels, authentication of the
  requester, and prohibited data in support submissions;
- client diagnostic bundle contents and explicit exclusions;
- severity levels, triage ownership, escalation paths, acknowledgement targets,
  incident declaration, after-hours routing, and status communications;
- handling for authentication, authorization, scope concealment, payment uncertainty,
  sensitive-data exposure, malicious files, provider outages, and unavailable audit
  evidence;
- telemetry-to-support correlation without exposing tokens, PII, or internal security
  details.

The SPA may display only server-issued safe request/correlation identifiers. It must not
generate an identifier and imply that the backend recorded it when propagation failed.

## P0D-018: Production provider selection

**Status:** BLOCKED — architecture/security/procurement approval required  
**Depends on:** P0D-004, P0D-005, P0D-009 through P0D-014

Approve the production provider and contract for:

- private object storage and encryption/key management;
- malware scanning/quarantine and scan-result authenticity;
- Saudi mobile OTP, WhatsApp, and email delivery;
- transactional and in-app notification delivery;
- CAPTCHA/Turnstile or other approved public-form abuse protection.

For each provider, record data region, subprocessors, credentials/workload identity,
network boundaries, encryption, retention, logs, webhook/signature verification,
idempotency, rate limits, quotas, templates/sender identities, Arabic support,
delivery-status semantics, retries, timeouts, circuit breaking, fail-open/fail-closed
behavior, monitoring, incident contacts, portability, and exit plan.

Backend constraints remain mandatory: object storage is private; files are unavailable
until scan state is `CLEAN`; signed URLs are short-lived bearer credentials; OTPs are
hashed, bounded, and abuse-protected; provider delivery claims are not accepted from the
client; public-form protection fails according to approved server policy.

No provider name or production credential is selected in this document.

## P0D-019: Data export and secure-delivery policy

**Status:** BLOCKED — business/privacy/security/legal approval required  
**Depends on:** P0D-008 through P0D-014 and P0D-018

Approve per export type:

- business purpose, data owner, eligible roles, atomic permission, exact scope, field
  sensitivity, and separation-of-duties requirements;
- permitted formats and encoding, with CSV formula-injection protection where relevant;
- allowlisted fields, default and maximum date ranges, row/file limits, pagination or
  asynchronous-job thresholds, and rate limits;
- masking/redaction rules and whether unmasked export requires step-up, reason capture,
  dual approval, or notification;
- audit metadata, excluding exported record contents and PII;
- synchronous download versus generated private file delivery;
- encryption, checksum, filename, short-lived access, one-time access if required,
  expiry, revocation, cleanup, failed-job handling, and recipient verification;
- browser handling that prevents persistent cache/storage and revokes object URLs;
- retention/legal hold and secure deletion of generated exports.

Exports are separate backend operations, not oversized list requests. Email or chat
attachments are prohibited unless specifically approved with equivalent access and
expiry controls.

## P0D-020: Accessibility target and test method

**Status:** BLOCKED — target/version and formal evidence method require approval  
**Depends on:** P0D-001, P0D-002, P0D-003

WCAG-aligned keyboard, visible focus, screen-reader, contrast, zoom/reflow, and
programmatic error-announcement behavior is mandatory. Approve:

- the exact WCAG version and conformance level;
- supported browser, operating-system, screen-reader, zoom, text-spacing, high-contrast,
  reduced-motion, pointer, touch, and keyboard test matrix;
- automated rule set and tooling, including the rule that automation is not sufficient
  by itself;
- manual component and end-to-end test scripts for navigation, dialogs, tables, boards,
  charts, forms, validation, status changes, timeouts, notifications, and destructive
  actions;
- Arabic RTL and English LTR assistive-technology coverage;
- severity classification, exception process, accountable accessibility reviewer, and
  release evidence format.

Minimum behavior includes semantic landmarks/headings, logical focus and reading order,
skip/navigation mechanisms, keyboard operation without traps, visible focus, accessible
names/descriptions, status and error announcements, error identification and recovery,
non-color cues, contrast, zoom/reflow without loss of critical functionality, target
size appropriate to the approved standard, reduced motion, and accessible timeout
warnings.
