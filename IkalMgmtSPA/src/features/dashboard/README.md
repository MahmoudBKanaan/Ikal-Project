# Dashboard feature

`/dashboard` is a lazy, authenticated-shell route backed exclusively by the
permission- and scope-filtered `GET /api/v1/dashboard` projection.

## Contract and authorization

The SPA issues exactly one aggregate request and never counts source-list payloads.
Unauthorized module properties are omitted by the server and are therefore not
rendered as zero-value cards. The projection exposes permission-filtered quick actions.

No persistence entity is exposed. `DashboardUnavailableViewModel` is the only current
production page model. `DashboardProjectionViewModel` defines the required
presentation boundary, but its DTO adapter must be added from the approved generated
OpenAPI type when the dependency is resolved. See ADR-006.

The minimum projection contains:

- backend-generated UTC timestamp;
- order count, exact monetary total and server-defined order-stage counts;
- unresolved complaint, open application, pending HR request, inventory and
  security-alert counts;
- a finance section containing only the authorized purchasing, payroll and accounting
  submetrics;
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

Dashboard data is not persisted in browser storage. Scope transitions abort the prior
request before the new projection is loaded, and a late prior-scope response cannot
replace the active result.

Date filtering is not rendered because the aggregate contract has not declared
supported/default ranges. Metric deep links are not rendered because target routes and
authorization descriptors are not approved. Nullable module sections support
permission-limited projections: omitted sections are not treated as zero. KPI cards
and the textual order-stage chart stack at mobile widths.
