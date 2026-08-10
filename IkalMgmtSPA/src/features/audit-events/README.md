# Audit Events

Private lazy route `/audit/events`, behind default-false `auditEvents`.

Verified operations are `GET /api/v1/audit/events`,
`POST /api/v1/audit/events/search`, and `GET /api/v1/audit/events/{id}`, all
guarded by `audit.read`. No audit export endpoint or export permission exists, so
export remains unavailable and no permission is invented.

The handwritten adapter maps the management response to a privacy-minimal view
model. It omits IP address, user agent, and raw `detailsJson`; list rows expose only
whether details exist. Persistence entities are never exposed.

Query identity includes company, legal entity, brand, outlet, kitchen, actor,
action, resource type/ID, request ID, UTC range, limit, and offset. Backend search
currently scopes company, legal entity, and brand but not outlet/kitchen. All five
frontend scopes remain in the cache key, and scope change cancels requests, clears
non-persistent audit queries, and closes detail views.

Desktop uses a table, tablet a compact scrollable table, and mobile equivalent
cards. There are no hover-only actions. Arabic and English metadata are equivalent;
UUIDs use `bdi`, and UTC instants render through the shared Asia/Riyadh formatter.
The projection contains no money, so currency is not invented.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled/submitting,
safe-not-found, and success states are modeled with accessible live/busy/error
semantics.

Audit data never enters persistent storage/cache, logs, analytics, real-data
screenshots/fixtures, or sensitive URL filters. In-memory data clears on logout,
terminal session failure, permission loss, and scope change. IP address, user agent,
and raw details JSON never appear in queue rows.

The viewer is append-only and read-only. It exposes no create, update, or delete
control. The page provides in-memory action, resource-type, request-ID, and UTC
range filters; these values are submitted through the adapter and are never copied
to the URL. Available rows and the detail sheet show timestamp, actor, action,
resource, returned scope identifiers, and request ID. The implemented backend
projection has no risk marker, so the sheet labels it unavailable instead of
inventing one.

Detail JSON is parsed only after an on-demand detail response. Parsing is bounded
to 65,536 source characters, eight levels, and 1,000 nodes. The structured viewer
recursively renders ordinary React text nodes and never injects or executes HTML.
Invalid or oversized JSON is rejected rather than displayed as markup.

Export remains disabled: there is no explicit export operation, permission,
approved bounds, delivery mechanism, or immutable export-audit contract. Request
IDs may be passed to an injected support callback, but no support URL is assembled
and no secret-bearing query string is created. Correlation ID is absent from the
current response and is not inferred.

## API, query, permission, fixture, and acceptance evidence

- API: the verified list/search/detail operations above. Export is absent.
- Query key:
  `["audit","events",companyId,legalEntityId,brandId,outletId,kitchenId,actorUserId,action,resourceType,resourceId,requestId,createdFrom,createdTo,limit,offset]`.
- Permissions: exact `audit.read`; export permission is `null`. Backend scope,
  authorization, 403, and safe/concealed 404 remain final.
- Feature flag: `auditEvents`, default `false`; no navigation, prefetch, API request,
  export, or functional disabled-route screen.
- Fixtures: reserved documentation UUIDs and synthetic action/resource strings only;
  no real actor, IP, agent, event details, or identifiers.
- Component/unit specification:
  `src/features/audit-events/audit-events.test.tsx`.
- E2E specification: `e2e/audit-events.spec.ts` covers disabled direct URL, refresh,
  zero API calls, and empty browser storage on desktop/mobile. Activated happy path,
  denial, session expiry, and backend failure are reserved pending IFM-BE-036.
- Execution note: these tests were added but not run for SCR-37-007–SCR-37-011 at
  the user’s explicit request. The SCR-37-020–SCR-37-024 specifications were also
  not run.
