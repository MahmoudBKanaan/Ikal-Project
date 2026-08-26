# Branch Selector

The lazy private route is `/scope/outlets`. `branchSelector` defaults false, so direct
access fails closed and no navigation or API request is activated. ADR-009 records the
READY/P0D-009 conflict.

Verified backend operations:

- `searchOutlets`: `outlet.read`, required `ikalCompanyId`, optional `brandId`;
- `searchKitchens`: `kitchen.read`, required `ikalCompanyId`, optional `outletId`.

Adapters consume generated `OutletSummary` and `KitchenSummary` projections. They expose
scope IDs, bilingual outlet/kitchen and brand names, type, city, state, weekly hours,
and kitchen capacity. Addresses and coordinates remain excluded. The query key includes
all scope dimensions and scope transitions use shared cancellation/cache clearing.

Responsive outlet cards contain their authorized kitchens and provide equivalent
desktop/tablet/mobile controls. Arabic/English names and bidi-isolated types are
supported. Neither response contains selector time or currency values.

OpenAPI generation, live 403/404 handling, and permission guards remain blocked by
P0D-017/API-001, AUTH-002, and P0D-009. No live response is persisted, logged, sent to
analytics, or captured in operational fixtures.

The success view provides local search over the already authorized projection using
outlet name, backend brand label when present, city, type, and status. It never searches
unrestricted data. Cards show operating status and linked kitchen buttons/countable
indicators from the independently authorized kitchen response.

The backend constructs selector projections after exact company/brand/outlet/kitchen
scope filtering. Revoked, inactive, guessed, and cross-outlet selections are discarded;
the runtime clears invalid dependent scope and uses the application scope-transition
boundary for a safe route fallback.

Component evidence covers safe adapters, scope keys, states, search, RTL/LTR,
permission-limited presentation, disabled inactive controls, and filtered-empty
behavior. Gated browser evidence covers direct URL, refresh, URL stability, and absence
of persistent outlet selection. Authenticated success, denial, session expiry, and
backend-failure E2E remain blocked.

`branchSelectorReadPlan` independently gates outlet and kitchen reads by `outlet.read`
and `kitchen.read`. Brand-kitchen assignments additionally require a real read
contract; the backend exposes no assignment GET, so assignment loading stays false.

Recent choices contain at most five opaque `{outletId, kitchenId}` pairs. Names,
addresses, cities, permissions, payloads, and business metadata are not stored.
Selection uses the shared scope transition, which cancels requests and clears the
query client—including order, menu, and employee/HR domains—before committing scope.
