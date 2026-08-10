# Settings

Private lazy route `/settings`, behind default-false `settings`.

The hub uses frontend-specific section models rather than persistence entities.
Its runtime calls only verified operations: current session, self-service
revoke-all, and notification templates. The backend currently has no company
settings controller or OpenAPI path, so that requested panel is explicitly
unavailable rather than backed by invented data. All other settings panels are
removed from the retained local runtime.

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

| Panel              | Owning API                            | Read permission            | Manage permission     | Status                  |
| ------------------ | ------------------------------------- | -------------------------- | --------------------- | ----------------------- |
| Profile            | `GET /api/v1/auth/session`            | Authenticated current user | None defined          | Available read-only     |
| Notifications      | `GET /api/v1/notifications/templates` | `notification.read`        | `notification.manage` | Available by permission |
| Sessions           | `POST /api/v1/auth/session/revoke-all` | Authenticated current user | Self-service action   | Available               |
| Company settings   | None                                  | None                       | None                  | Explicitly unavailable  |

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

No protected integration-health projection exists. The panel remains explicitly
unavailable and exposes no secret, token, sender credential, provider key, fake
status, or provider configuration.

Current-session read and revoke-all operations exist, and shared session cleanup
cancels requests, clears query/in-memory state and signed URLs, unregisters IFM
service workers, and deletes IFM browser caches. Backend self-service logout-all is
available at `POST /api/v1/auth/session/revoke-all`. A successful revoke-all clears
SPA session, scope, query, signed-URL, service-worker, and application cache state,
then returns to login.

Post-MVP and unavailable panels are either disabled or explicitly labeled and
never expose functional controls.

No tests, type-check, lint, build, or E2E execution was performed for
SCR-40-001–SCR-40-026 at the user's request.
