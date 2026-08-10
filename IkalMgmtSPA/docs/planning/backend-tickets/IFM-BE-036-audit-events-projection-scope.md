# IFM-BE-036 — Audit Events projection and scope

Publish audit list/search/detail operations in the frozen OpenAPI baseline with
operation IDs, request/response schemas, bounds, error envelopes, and integration
tests.

Define privacy-minimal list versus sensitive detail projections. Document masking
and authorization for IP address, user agent, and details JSON; never require the
browser to parse or sanitize arbitrary audit JSON for list rows. Prefer a
documented structured detail schema over an arbitrary serialized JSON string and
define size/depth limits.

Confirm whether outlet/kitchen scope and filters are required. If export remains in
scope, define a dedicated permission, bounded filters/ranges, masking, immutable
export audit, expiry, and secure delivery under P0D-019. No frontend export may
exist before that contract.

Confirm whether a server-authored risk marker is part of the projection and define
its enum/meaning; the frontend must not calculate risk. Add correlation ID when it
is distinct from request ID and define the approved support-tool handoff contract,
including which identifier is safe to display or copy. No secret, token, signed
URL, or sensitive payload may be placed in a support link.
