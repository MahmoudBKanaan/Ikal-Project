# ADR-009: Branch Selector activation gate

Status: Proposed

The task labels `/scope/outlets` READY. Backend list contracts exist for outlets
(`outlet.read`) and kitchens (`kitchen.read`), but P0D-009, frozen OpenAPI, and
frontend effective permission/scope loading remain unresolved.

The route and backend-verified selector adapters may be implemented behind the
`branchSelector` flag, which defaults false. Production navigation, requests, and
functional direct access remain disabled until both permissions and the approved
company/legal-entity/brand/outlet/kitchen hierarchy are available.

Selector adapters exclude outlet addresses and coordinates and kitchen capacity.
They must not combine lists unless each response was independently server-authorized.
