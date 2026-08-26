# IFM-BE-020: Storage Locations activation contract

> **HISTORICAL (post-MVP scope) — not current implementation scope.** Inventory / storage
> (KB IFM-23) is in v3.1 local-dev scope. Remaining work is the contract below. See
> [ADR-049](../../decisions/ADR-049-adopt-kb-v3-1.md).

Status: BLOCKED (contract completeness). Original: BLOCKED / post-MVP.  
Frontend flag: `inventory`

Define and implement the storage-location management projection before activating
`/storage-locations`. The contract must specify the entity, relationship to outlet
and kitchen, status, optional manager exposure, all five scope dimensions, stable
permission codes, pagination, safe `403/404`, version conflicts, and supported
administration actions. Publish the operations in the frozen OpenAPI baseline with
bilingual success/error fixtures and integration tests.

The ticket does not authorize stock, transfer, procurement, valuation, or other full
inventory behavior.

## Contract decisions required before implementation

The product/backend owners must approve and publish, rather than leave the frontend
to infer:

1. The opaque identifier, bilingual display fields, stable code, location type,
   lifecycle/version fields and whether any address-like fields are necessary.
2. Whether a location belongs to exactly one outlet, exactly one kitchen, either
   parent, both, or neither; valid reassignment and deletion behavior.
3. The complete server enum and allowed transitions for status, including who owns
   each transition and whether reasons or dual control are required.
4. Whether “manager” means an internal user, employee, role assignment or another
   projection; minimum fields, masking, permission and retention.
5. Company, legal-entity, brand, outlet and kitchen scope behavior, including
   cross-scope administration and concealed-resource `404` policy.
6. Stable read, create, update and lifecycle permission codes. Relationship and
   manager access must be independently permissioned if they reveal more data.
7. Exact list/detail/create/update/activate/deactivate operations, pagination,
   sorting/filter allowlists, validation envelopes, optimistic versioning,
   idempotency, audit and correlation behavior.

## Explicit non-goals

The contract and route are limited to location administration. They must not include
or imply inventory items, balances, quantities, movements, transfers, receiving,
issuing, stock counts, reservations, procurement, suppliers, costing, valuation,
replenishment, expiry tracking or inventory reporting. Those require separate
decisions and activation gates.

## Completion evidence

- accepted product and architecture decisions;
- versioned OpenAPI operations/types and changelog entry;
- backend authorization and two-scope isolation tests;
- representative synthetic Arabic/English success and error fixtures;
- integration tests for safe `403/404`, `409`, `422`, `429` and duplicate submission;
- privacy, accessibility, QA and operational reviewer links.
