# Reports

Private lazy route `/reports`, behind default-false `reports`.

The KB marks Reports as MVP with a backend gap. Repository and OpenAPI inspection
found no report hub, domain report, aggregate, drill-down, or report-export
operation and no report-specific read/export permission. All operation and
permission constants therefore remain `null`; access fails closed and no
persistence entity or fabricated KPI model is exposed.

The query identity includes company, legal entity, brand, outlet, kitchen, and
date range. Scope change cancels requests, clears incompatible non-persistent
queries, closes detail, and returns to a valid route. No scope field is sent until
an approved operation defines it.

Desktop uses a responsive card grid, tablet two columns, and mobile stacked cards
with equivalent unavailable states and no hover-only actions. The route has
localized metadata and breadcrumbs and supports direct refresh, but remains absent
from navigation while default-disabled.

Arabic RTL and English LTR provide equivalent metadata, labels, states, and
unavailable sections. Future identifiers must use `bdi`, instants use the shared
Asia/Riyadh formatter, and money may use only backend exact values and currency
codes. The browser never calculates authoritative totals.

Loading, empty, filtered-empty, permission-limited, validation, conflict/stale,
rate-limit, integration-error, offline, disabled/submitting, safe not-found, and
structurally empty success states are modeled with accessible live/busy/error
semantics.

Report data and filter values are prohibited from URLs, persistent storage/query
caches, logs, analytics, real-data screenshots/fixtures, and stale caches. Signed
URLs may never be persisted. In-memory state clears on route exit, logout,
terminal session failure, permission loss, scope change, and download
completion/expiry.

Component specifications are in `src/features/reports/reports.test.tsx` and cover
fail-closed permissions/operations, all-five-scope identity, every state,
responsive/localization policies, exact-money rules, and privacy.

## API, query, permission, fixture, and acceptance evidence

- API: no approved report aggregate, domain report, drill-down, or export
  operation exists; every operation remains `null`.
- Query key:
  `["reports","hub",companyId,legalEntityId,brandId,outletId,kitchenId,dateFrom,dateTo]`.
- Permissions: report-specific read and export permissions are undefined and
  remain `null`; access fails closed and backend 403/concealed 404 remain final.
- Feature flag: `reports`, default `false`; the disabled route has no navigation,
  prefetch, API request, export, or functional report screen.
- Fixtures: structural catalogue codes, reserved labels, and empty projections
  only. No real orders, complaints, applicants, employees, security events,
  identifiers, money, or exported data.
- Component specification: `src/features/reports/reports.test.tsx`.
- E2E specification: `e2e/reports.spec.ts` covers disabled direct URL, refresh,
  zero API calls, and empty browser storage. Activated happy path, denial, session
  expiry, and backend failure remain pending IFM-BE-038.

## MVP catalogue and reporting boundary

The formal catalogue is orders, complaints, recruitment, HR, and security. It is
metadata only until IFM-BE-038 supplies permission-filtered server projections.
The browser must not aggregate unrestricted domain lists, calculate KPIs, derive
security risk, or construct export files.

The page contains disabled date controls, an active-scope summary, and unavailable
KPI/chart/drill-down/export states so the responsive information architecture can
be reviewed without implying functionality. Controls remain disabled because
supported date bounds and scope dimensions do not exist.

Charts are not rendered without backend series. Every future chart requires an
accessible label, textual summary, and tabular equivalent using the same
server-provided values. Controlled export remains disabled until P0D-019 and an
explicit permissioned, bounded, masked, audited, expiring delivery contract are
approved.

UTC report instants must pass the strict UTC parser and render through the shared
Asia/Riyadh formatter. MVP monetary report fields must be exact decimal strings
with the backend-provided `SAR` currency code and use the shared exact-money
formatter; JSON numbers and browser recalculation are rejected.

Each catalogue member has an independent aggregate gate, currently `false` for
orders, complaints, recruitment, HR, and security. A report gate may become true
only when its implemented aggregate, permission, scope, error, drill-down, and
acceptance evidence are complete. The route-level `reports` flag also remains
default false, absent from navigation, and non-prefetching. Direct URLs return the
generic unavailable boundary rather than a fake functional report.

No tests, type-check, lint, build, or E2E execution was performed for
SCR-39-001–SCR-39-099 at the user's request.
