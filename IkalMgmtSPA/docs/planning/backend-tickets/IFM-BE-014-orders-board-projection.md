# IFM-BE-014 — Orders Board projection

Status: BLOCKED

Update and verify the management order board contract:

- serialize every monetary amount as an exact decimal string with currency code;
- add stable display order number, payment status, safe brand/outlet labels, and
  server-generated urgent exception indicators where approved;
- publish allowed transition/action metadata or keep UI permission/state guarded;
- confirm legal-entity/brand/outlet/kitchen filtering and cross-scope isolation;
- specify cancellation reasons, alerts and refresh/realtime policy under P0D-014;
- freeze OpenAPI and add Arabic/English contract, transition, conflict and audit tests.
