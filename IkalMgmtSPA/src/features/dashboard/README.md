# Dashboard feature

`/dashboard` is a lazy, authenticated-shell route. It deliberately renders a backend
dependency state rather than invented KPIs.

## Contract and authorization

The approved OpenAPI baseline contains no IFM dashboard aggregate operation or
dashboard read permission. The page therefore issues no request, performs no
client-side aggregation, and exposes no action. Activation requires a server-filtered
projection based on effective permissions and the current scope, plus safe 403/404
behavior. `IFM-DASHBOARD-PROJECTION` tracks that dependency.

No persistence entity is exposed. `DashboardUnavailableViewModel` is the only current
production page model. `DashboardProjectionViewModel` defines the required
presentation boundary, but its DTO adapter must be added from the approved generated
OpenAPI type when the dependency is resolved. See ADR-006.

The minimum projection contains:

- backend-generated UTC timestamp;
- order count, exact monetary total and server-defined order-stage counts;
- unresolved complaint, open application, pending HR request and security-alert counts;
- permission-filtered quick actions with backend-authoritative availability.

All success data comes from one scope- and permission-filtered operation. The browser
must not compose these values from other endpoints.

## Scope and cache

The reserved query key is:

`dashboard / projection / company / legal entity / brand / outlet / kitchen`

Every absent identifier is represented by `null`. The shared app-state scope-change
operation cancels in-flight work and removes scope-bound cache entries before the new
scope becomes active.

## Presentation and evidence

The route uses the shared desktop/tablet/mobile shell, bilingual RTL/LTR content,
semantic status regions, keyboard-operable navigation, and no hover-only action.
Exact breakpoint approval remains blocked by P0D-002. Unit evidence covers canonical
route resolution, all five scope dimensions, bilingual rendering, bidi isolation,
Asia/Riyadh time, exact currency display, all standard read states, permission-limited
presentation and disabled actions. Dashboard browser evidence covers direct URL,
refresh and the safe dependency state at desktop/mobile widths.

No dashboard request currently exists, so there are no fixtures containing operational
data and no dashboard data enters URLs, browser storage, logs, analytics, screenshots
or persistent caches. The MVP route is explicitly gated by `dashboardAggregate`,
which defaults to `false`. Disabled navigation is absent and direct navigation returns
the safe unavailable state without a Dashboard or API request. Activation requires
IFM-BE-001 and ADR-006 approval.

Date filtering is not rendered because the aggregate contract has not declared
supported/default ranges. Metric deep links are not rendered because target routes and
authorization descriptors are not approved. Nullable module sections support
permission-limited projections: omitted sections are not treated as zero. KPI cards
and the textual order-stage chart stack at mobile widths.
