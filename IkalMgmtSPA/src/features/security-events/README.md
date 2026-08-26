# Security Events

Private lazy route `/audit/security-events`, behind default-false
`securityEvents`.

Verified backend operations are canonical list/filter and detail with `audit.security.read`, plus
reasoned resolution with the independent `audit.security.resolve` permission.
Backend authorization, 403, and concealed 404 remain final. The adapter exposes a
frontend-specific projection and omits IP address, user agent, and raw details JSON.

The query key includes company, legal entity, brand, outlet, and kitchen plus all
server search fields. The implemented backend accepts company scope only. Other
scope IDs isolate caches and trigger cancellation, clearing, and detail closure;
they are not sent as invented filters.

Desktop/tablet use a responsive table and mobile uses equivalent cards. Resolution
is shown only for unresolved events when the independent permission exists, and
the server remains authoritative. There are no hover-only actions.

Arabic RTL and English LTR provide equivalent page metadata, labels, states, and
actions. Identifiers render through `bdi`, and UTC instants use the shared
Asia/Riyadh formatter. The response has no monetary value, so currency and client
financial calculations are not invented.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled/submitting, safe
not-found, and success states are modeled with accessible busy/live/error
semantics.

Security data and filter values are prohibited from URLs, persistent storage and
query caches, logs, analytics, and real-data screenshots/fixtures. IP address,
user agent, and raw details are excluded from the view model. Sensitive in-memory
state clears on logout, terminal session failure, permission loss, and scope
change.

Component specifications cover adapters, permission separation, all-five-scope
query identity, states, responsive equivalence, privacy, Riyadh time, and RTL/LTR.
The browser specification covers default-disabled direct URL, refresh, zero API
calls, and empty browser storage. Activated happy path, denied access, session
expiry, and backend failure remain reserved until integration is activated.

## API, query, permission, fixture, and acceptance evidence

- API: `GET /api/v1/audit/security-events`,
  `GET /api/v1/audit/security-events/{id}`, and
  `POST /api/v1/audit/security-events/{id}/resolve`. The resolution body requires
  a 3–500 character `reason`.
- Query key:
  `["audit","security-events",companyId,legalEntityId,brandId,outletId,kitchenId,actorUserId,eventType,riskLevel,status,requestId,unresolvedOnly,createdFrom,createdTo,limit,offset]`.
- Permissions: `audit.security.read` for list/detail and the independent
  `audit.security.resolve` for resolution. Backend authorization and
  concealed 404 remain final.
- Feature flag: `securityEvents`, default `false`; the disabled route has no
  navigation, prefetch, API request, or functional screen.
- Fixtures: reserved documentation UUIDs, synthetic event types, and non-routable
  example IP addresses only. No real actor, request, IP, user agent, details, or
  security data.
- Component specification:
  `src/features/security-events/security-events.test.tsx`.
- E2E specification: `e2e/security-events.spec.ts`.

## Security-specific behavior and contract gaps

This screen is visually and semantically distinct from `/audit/events`. Risk tabs
filter only by the backend `riskLevel`; severity is never calculated by the
browser. Event types are displayed exactly as returned. Suspicious login, OTP, and
permission indicators require a backend-owned event taxonomy and are not inferred
from arbitrary strings.

The detail sheet displays the permitted actor, request, time, risk, status, and
immutable `resolvedAt`/`resolvedBy` evidence. IP address is deliberately shown as
restricted, and user agent/raw details remain excluded because the current
response does not expose a permission/masking distinction.

Resolution requires confirmation, a reason, and uses the response as authority.
The server records `resolvedAt`, `resolvedBy`, and `resolutionReason` while keeping
the original detection fields append-only, and writes separate audit evidence.

Dashboard linkage remains unavailable until a permission-filtered aggregate and
deep-link contract exists. No client aggregate, alert count, or severity
calculation is performed. These gaps are tracked in IFM-BE-037.

The backend production compilation is verified. Full test compilation and SPA
type-checking remain subject to the repository/environment blockers documented in
the implementation handoff.
