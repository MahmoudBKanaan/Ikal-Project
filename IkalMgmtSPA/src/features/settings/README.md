# Settings

Private lazy route `/settings`, behind default-false `settings`.

The hub uses frontend-specific section models rather than persistence entities.
Its runtime calls generated operations for current session, runtime capabilities,
self-service revocation, organization, notification templates, provider health,
and non-secret integration configuration. The six panels are profile/language/
session, company, notifications, identity, provider health, and integrations.

Authorization is distributed by section. Notification read/manage use
`notification.read`/`notification.manage`; content defaults use
`content.manage`. Sections without an approved permission do not invent one.
Backend 403 and concealed 404 remain final.

Every section query key contains company, legal entity, brand, outlet, kitchen,
department, sales channel, and self whenever those dimensions are selected.
Scope change cancels requests, clears incompatible non-persistent data, closes
details, and returns to a valid route.

Desktop uses a responsive card grid, tablet two columns, and mobile stacked cards
with equivalent fields/actions, 44px targets, and no hover-only behavior. Arabic
RTL and English LTR provide equivalent metadata, labels, states, and sections.
Scope identifiers use `bdi`. Future UTC instants must use Asia/Riyadh and money
must use exact backend values/currency codes; current projections expose neither.

Loading, empty, filtered-empty, permission-limited, validation, conflict/stale,
rate-limit, integration-error, offline, disabled/submitting, safe not-found, and
success states are modeled with accessible live/busy/error semantics.

Provider secrets, raw tokens, production credentials, and sensitive settings are
prohibited from URLs, persistent storage/query caches, logs, analytics, and
real-data screenshots/fixtures. Sensitive in-memory data clears on route exit,
logout, terminal session failure, permission loss, and scope change.

## API, query, permission, fixture, and acceptance evidence

- Query key:
  `["settings",sectionCode,companyId,legalEntityId,brandId,outletId,kitchenId]`.
- Feature flag: `settings`, default `false`; the disabled route has no navigation,
  prefetch, API request, mutation, or functional settings screen.
- Fixtures: structural section codes and synthetic scope labels only. No real
  profile, session, notification, provider, integration, credential, token, or
  support data.
- Component specification: `src/features/settings/settings.test.tsx` covers
  rendering, absence of uncontracted forms, distributed permissions, all-five
  scopes, errors/states, privacy, and RTL/LTR.
- E2E specification: `e2e/settings.spec.ts` covers disabled direct URL, refresh,
  zero API calls, and empty browser storage. Activated happy path, denied access,
  session expiry, and backend failure remain pending IFM-BE-039.

## Panel ownership

| Panel                    | Owning API                                    | Read permission            | Manage permission                          |
| ------------------------ | --------------------------------------------- | -------------------------- | ------------------------------------------ |
| Profile/language/session | Auth session and revoke-all                   | Authenticated current user | Self-service action                        |
| Company                  | Organization company/departments/cost centres | `organization.read`        | `organization.manage` and unit permissions |
| Notifications            | Notification templates                        | `notification.read`        | `notification.manage`                      |
| Identity                 | Runtime config and authentication policy      | `security.read`            | None                                       |
| Provider health          | Integration health                            | `integration.read`         | None                                       |
| Integrations             | Provider/account search                       | `integration.read`         | `integration.manage`                       |

There is deliberately no monolithic `/settings` operation or umbrella permission.
Every future panel must retain its owning domain API, permission, scope, cache,
privacy, and audit behavior.

The current-user/effective-access contract is already implemented at
`GET /api/v1/auth/session`; it returns identity, company, INTERNAL user type,
account status, MFA state, effective permissions, and resolved scopes without
credential material. A duplicate endpoint is not created.

Language switching calls the existing app-state locale action, which persists only
the safe preference, cancels locale-sensitive requests, updates HTML `lang`/`dir`,
invalidates localized server state, and rerenders without logout.

Provider health is server-authoritative and reflects active dev fault simulation,
failed delivery aggregates, provider/account state, and recovery after faults are
cleared. Integration configuration exposes credential presence only, never secret
references, tokens, sender credentials, provider keys, or raw payloads.

Current-session read and revoke-all operations exist, and shared session cleanup
cancels requests, clears query/in-memory state and signed URLs, unregisters IFM
service workers, and deletes IFM browser caches. Backend self-service logout-all is
available at `POST /api/v1/auth/session/revoke-all`. A successful revoke-all clears
SPA session, scope, query, signed-URL, service-worker, and application cache state,
then returns to login.

DEV controls are shown only when the backend session confirms both the
`system.dev.simulate` permission and an active `DEV_SUPER_ADMIN` role. The panel
supports reset/seed, provider fault/recovery, outbox processing, message
delivery/failure, and clock advancement through generated operations.
