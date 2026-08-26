# IFM MVP Definition of Done and Launch Gate

> **HISTORICAL (local-dev implementation scope) — not current implementation scope.**
>
> DONE-007 and any criterion that treats a v3.1 capability as post-MVP / out of IFM
> record the pre-v3.1 split. Knowledge Base **v3.1** is the sole implementation scope
> for local-dev operationality. See
> [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and
> [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md).
>
> Production launch evidence in this file remains a future production-hardening
> gate (KB Part XIV). It must not be used to exclude a v3.1 capability from local-dev
> work.

## Gate policy

This document defines mandatory P0 completion criteria for the Ikal Foods Management
SPA. A criterion remains incomplete until its evidence exists and has been reviewed.
Passing unit tests, a successful build, or visual completion alone does not satisfy the
launch gate.

The release decision must record:

- candidate version and immutable artifact identifier;
- environment and validation date;
- evidence link for every criterion;
- reviewer and accountable approver;
- unresolved deviations, with owner and expiry;
- final `GO` or `NO-GO` decision.

P0 criteria cannot be waived by an undocumented exception. Any reduction in MVP scope
requires an approved product decision and corresponding knowledge-base, route,
contract, test, and operational-documentation updates.

## DONE-001: Complete, approved route and action scope

**Priority:** P0  
**Status:** Incomplete

All MVP routes and actions are implemented or formally removed by an approved scope
decision. No dead, placeholder, unauthorized, or misleading navigation remains.

Required evidence:

- a version-controlled route and navigation inventory;
- each route mapped to its screen, feature state, permission, scope, queries,
  mutations, and acceptance tests;
- automated tests proving enabled navigation resolves to a working route;
- automated tests proving disabled features are not navigable and make no API calls;
- an approved decision reference for every removed or deferred MVP route/action;
- keyboard, deep-link, refresh, unknown-route, and safe-access-denial coverage.

Fail the gate if any visible control has no working authorized outcome, any production
route is an unapproved placeholder, or any removed feature remains discoverable as
functional navigation.

## DONE-002: Complete and verified frontend API contracts

**Priority:** P0  
**Status:** Incomplete

Every frontend-required API contract exists, is typed from or mechanically verified
against the current backend OpenAPI document, and passes integration tests.

Required evidence:

- a route/action-to-OpenAPI-operation traceability matrix;
- a reproducible OpenAPI retrieval and frontend type-generation or verification step;
- CI failure when generated/verified contract artifacts drift;
- contract coverage for success envelopes, safe failures, pagination, localization,
  direction, validation, authorization, concealment, conflict, and rate limiting;
- integration tests against the real backend contract for all critical reads and
  mutations;
- no handwritten DTO that can silently diverge from an authoritative OpenAPI schema.

Fail the gate for a missing operation, unverified request/response type, undocumented
contract workaround, or mocked-only critical workflow.

## DONE-003: Safe, authorized, auditable mutations

**Priority:** P0  
**Status:** Incomplete

Every mutation is authorized by the server, exact-scope aware, conflict safe, auditable
where required, and protected from duplicate submission.

Required evidence:

- a mutation inventory mapped to permission, scope, valid source states, target state,
  validation, audit obligation, and duplicate-submission strategy;
- backend integration tests for allowed, denied, concealed, stale/conflicting, invalid,
  replayed, and cross-scope requests;
- UI controls that prevent accidental concurrent submission without treating the
  disabled state as authorization;
- idempotency keys for operations whose backend contract requires them;
- explicit handling for timeouts and unknown outcomes without blind automatic replay;
- post-mutation reconciliation from server state;
- correlation/request identifiers available for support and audit investigation.

Fail the gate if the client can assert authoritative actor, permission, scope, price,
total, financial state, publication state, or lifecycle transition; if a retry can
silently duplicate an effect; or if a required audit event is absent.

## DONE-004: Bilingual, bidirectional, responsive quality

**Priority:** P0  
**Status:** Incomplete

Arabic RTL and English LTR pass visual, component, accessibility, and end-to-end tests
at every supported desktop, tablet, and mobile viewport class.

Required evidence:

- a version-controlled supported viewport matrix;
- visual-regression baselines for both languages and directions;
- component tests for logical spacing, directional icons, tables, boards, charts,
  navigation, dialogs, forms, validation, truncation, and long content;
- automated accessibility checks plus keyboard-only and screen-reader review of
  critical workflows;
- end-to-end tests covering language switching and direction persistence;
- verification of focus order, focus visibility, landmarks, labels, error
  association, contrast, zoom/reflow, touch targets, and reduced motion;
- Arabic text, numerals, mixed-direction identifiers, dates, money, and
  `Asia/Riyadh` presentation checks.

Fail the gate for clipped critical content, directionally incorrect actions, inaccessible
workflow steps, horizontal page overflow that blocks use, or a workflow available in
only one supported language/direction/viewport.

## DONE-005: Sensitive browser-data handling

**Priority:** P0  
**Status:** Incomplete

Sensitive HR, applicant, customer, audit, and security data is not persisted in browser
storage and is cleared from application memory and caches on logout or effective-scope
change.

Required evidence:

- a browser data-classification and storage inventory;
- tests proving sensitive records and payloads never enter `localStorage`,
  `sessionStorage`, IndexedDB, Cache Storage, service-worker caches, persisted
  client-state stores, URLs, analytics payloads, or error-report breadcrumbs;
- centralized sensitive-query cache classification and eviction;
- logout tests covering successful logout, expired session, forced disablement, and
  network-failure paths;
- scope-change tests proving in-memory records, query caches, open details, downloads,
  object URLs, and derived exports are cleared before the new scope is rendered;
- HTTP cache-control verification for sensitive backend responses;
- private-file download and object-URL revocation tests;
- browser back/forward and multi-tab tests preventing sensitive redisplay.

Fail the gate if sensitive data survives logout/scope change, appears in persistent
browser storage or telemetry, or can be recovered through history, cache, another tab,
or a stale rendered view.

Authentication token storage must follow the approved backend/browser authentication
architecture. This criterion does not authorize selecting a token-storage mechanism in
the frontend without that decision.

## DONE-006: Operational launch readiness

**Priority:** P0  
**Status:** Incomplete

Security, privacy, observability, CI/CD, staging, backup/restore dependencies, and
operational runbooks pass the launch gate.

Required evidence:

- threat-model and security-review closure for authentication, authorization, scope,
  input/output handling, dependencies, supply chain, CSP, CORS/CSRF as applicable,
  file access, logging, and secrets;
- privacy review covering data minimization, masking, telemetry, consent/legal
  dependencies, retention, export, and incident handling;
- dashboards and alerts for frontend availability, version, errors, latency,
  authentication failures, authorization denials, contract failures, and critical
  workflows without sensitive payload collection;
- protected CI checks for formatting, linting, type checking, unit/component tests,
  OpenAPI drift, integration/E2E tests, accessibility, dependency/license scanning,
  production build, artifact provenance, and deployment validation;
- a production-like staging sign-off using the release candidate and approved
  integrations;
- backend/database/object-storage backup and restore evidence for dependencies affected
  by IFM workflows;
- tested deployment, rollback/forward-fix, incident response, access revocation,
  secret rotation, audit investigation, support, and disaster-recovery runbooks;
- staffed ownership and explicit go/no-go approval.

Fail the gate if a required control is untested, launch evidence is missing or stale,
production differs materially from the validated candidate, critical alerts have no
owner, or recovery depends on an untested assumption.

## DONE-007: Post-MVP isolation or complete activation

**Priority:** P0  
**Status:** HISTORICAL for local-dev implementation scope (ADR-049). Production launch isolation evidence remains a Part XIV concern and is Incomplete until a production candidate exists.

Post-MVP routes are either fully implemented against explicitly activated backend
modules or hidden behind the documented feature flags and excluded from MVP acceptance.

Required evidence:

- the post-MVP capability registry and deployment values;
- an approved activation decision for every enabled post-MVP capability;
- OpenAPI, permission, scope, audit, integration, security, and operational evidence
  equivalent to an MVP capability for every activation;
- route, navigation, prefetch, background-request, deep-link, and direct-URL tests
  proving disabled capabilities remain unavailable and make no API calls;
- an MVP test-plan exclusion list matching the disabled feature registry;
- release notes that distinguish MVP scope from separately approved activations.

Fail the gate if a post-MVP capability is partially functional, discoverable as a
working feature while disabled, enabled only by a client flag, exercised as MVP scope,
or launched without its backend module and operational dependencies.

## Evidence register

Populate this table for each release candidate. Do not replace evidence with
unverifiable statements. **Vitest, Storybook, and `pnpm test:e2e:synthetic` cannot
satisfy any DONE-* row.** Client DoD rows require executed `pnpm test:e2e:real`
evidence classified in
[IFM_CLIENT_DOD_EVIDENCE.md](IFM_CLIENT_DOD_EVIDENCE.md).

| Criterion | Status     | Evidence | Reviewer | Date |
| --------- | ---------- | -------- | -------- | ---- |
| DONE-001  | Incomplete | —        | —        | —    |
| DONE-002  | Incomplete | —        | —        | —    |
| DONE-003  | Incomplete | —        | —        | —    |
| DONE-004  | Incomplete | —        | —        | —    |
| DONE-005  | Incomplete | —        | —        | —    |
| DONE-006  | Incomplete | —        | —        | —    |
| DONE-007  | Incomplete | —        | —        | —    |
