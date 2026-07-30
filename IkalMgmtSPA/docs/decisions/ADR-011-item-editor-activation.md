# ADR-011: Item Editor activation and authority split

Status: Proposed

The KB labels the Item Editor READY. The implemented backend confirms item read and
update endpoints, but the IFM frozen OpenAPI baseline, authoritative browser session
permission/scope projection, P0D-009 hierarchy, and production file-provider workflow
are not yet approved.

Implement the lazy UUID route and backend-verified view adapter behind `itemEditor`,
default false. Reads require the exact effective `menu.read`; saves independently
require `menu.manage`; file controls independently require `file.manage`. UI guards
never replace backend authorization, and 403/404 responses remain safe.

Every item read is keyed by item ID plus company, legal entity, brand, outlet, and
kitchen. The existing scope transition cancels active work, clears server state, and
leaves the detail route. Do not request, prefetch, upload, or present a functional
editor until all activation dependencies are accepted.

The public active-item endpoint is not an editor preview contract. Draft preview stays
disabled until a protected endpoint applies the same customer projection rules without
publishing or exposing draft data. Live stale recovery also requires an authoritative
version/ETag; until then only the draft guard and explicit compare/reapply primitives
may ship behind the disabled feature.
