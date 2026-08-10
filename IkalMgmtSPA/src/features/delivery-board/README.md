# Delivery Board

Route: `/delivery` (`delivery-board`, private, lazy-loaded).

The module is post-MVP and quarantined under ADR-021. The
`deliveryOrchestration` feature flag defaults to `false`; consequently there is no
navigation entry, API request, prefetch, polling, mutation, or functional production
screen. Direct navigation and refresh return the shared unavailable state.

## Contracts and permissions

No approved OpenAPI operations, generated types, delivery DTOs, or permission codes
exist. `deliveryPermissionContract` is deliberately `null`, access fails closed, and
IFM-BE-016 owns activation. Backend `403` and safe `404` will remain authoritative.

| Contract item                    | Current API call/type/permission | Activation requirement                                                                 |
| -------------------------------- | -------------------------------- | -------------------------------------------------------------------------------------- |
| Board read and filters           | None                             | Permission-filtered, paginated projection and stable read permission                   |
| Assignment and lifecycle actions | None                             | Server-returned valid actions, mutation permissions, versioning, audit and idempotency |
| Realtime or polling              | None                             | Approved transport, visibility policy, rate limits and reconnect behavior              |
| Route/contact actions            | None                             | Privacy-minimal projection, masking and audited access rules                           |

There are no API fixtures while disabled. Activation fixtures must be OpenAPI-shaped,
synthetic, bilingual, scope-isolated, and free of real customer/courier PII.

## Scope and cache

The reserved query key is
`["delivery","board",companyId,legalEntityId,brandId,outletId,kitchenId]`.
All five dimensions are explicit. Future reads must use the common scope-transition
boundary to cancel in-flight work and evict incompatible data.

## UI, privacy, and evidence

The dormant page uses a two-column desktop information layout, a single-column tablet
layout, and compact mobile spacing. The same content appears at every width and there
are no hover-only controls. It has localized English LTR and Arabic RTL metadata and
breadcrumbs. Backend instants must use `Asia/Riyadh`, identifiers must use bidi
isolation, and currency must be rendered from exact backend values without client
calculation.

Loading, empty, filtered-empty, permission-limited, validation, conflict, rate-limit,
integration-error, offline, disabled, submitting, contract-unavailable, concealed
not-found, and inert success states are accessible. No success state implies an active
delivery workflow.

The page contains no customer, courier, phone, address, coordinates, route, GPS, or
operational data. It renders no scope IDs, persists no cache or form data, and forbids
payload logging, analytics, and PII-bearing fixtures. Live GPS, maps, courier movement,
estimated position, and tracking indicators are prohibited until an approved backend
source, freshness contract, privacy review, and accessibility alternative exist.

Unit tests cover the inactive model, five-part scope key, all shared states, privacy
and display policies, bilingual rendering, and safe denials. Playwright covers desktop
and mobile direct URL, refresh, zero requests/storage, and absent navigation.
Functional happy-path, authorization, session-expiry, and backend-failure evidence
remain blocked by ADR-021, IFM-BE-016, API-001, AUTH-002, and activation.

## Acceptance evidence

| Reviewer         | Status               | Required evidence                                                                    |
| ---------------- | -------------------- | ------------------------------------------------------------------------------------ |
| Product          | BLOCKED / unassigned | Activation decision and approved zones, lifecycle, promised-time and delay policy    |
| Backend          | BLOCKED / unassigned | IFM-BE-016, frozen OpenAPI, integration tests and deployment evidence                |
| Security/privacy | BLOCKED / unassigned | Contact/route/PII review, retention and observability review                         |
| Accessibility    | BLOCKED / unassigned | Keyboard, screen-reader, status-announcement, reflow and non-map alternative results |
| QA               | BLOCKED / unassigned | Desktop/tablet/mobile bilingual functional E2E evidence                              |

No row may be marked approved without an accountable reviewer and a durable evidence
link. SCR-19-099 remains blocked.
