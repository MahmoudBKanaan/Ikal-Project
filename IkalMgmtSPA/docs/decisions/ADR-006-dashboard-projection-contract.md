# ADR-006: IFM dashboard projection contract

Status: Proposed

SCR-04-020 requires one minimum dashboard projection containing order KPIs and stages,
unresolved complaints, open applications, pending HR requests, security alerts, and
permission-filtered quick actions. The frozen OpenAPI baseline and exact dashboard read
permission do not exist.

The frontend defines a presentation-only `DashboardProjectionViewModel` for those
required categories. Monetary values remain backend-provided currency codes and exact
decimal strings; generation time is a UTC instant displayed in Asia/Riyadh. Identifiers
are isolated for bidirectional text. Counts, order stages, labels, action availability,
and totals must come from one server projection filtered by effective permissions and
the full company/legal-entity/brand/outlet/kitchen scope.

The frontend must not assemble this projection from domain endpoints, infer hidden
counts, invent permission codes, or activate quick actions without server authority.
Until the backend operation, schemas, permission and error behavior are approved, the
production route renders `IFM-DASHBOARD-PROJECTION` and makes no request.
