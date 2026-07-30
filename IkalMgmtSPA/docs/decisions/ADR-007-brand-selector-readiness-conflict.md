# ADR-007: Brand Selector readiness and operating-scope conflict

Status: Proposed

The screen task labels `/scope/brands` READY and the backend implements
`GET /api/v1/brands` guarded by `brand.read`. The approved project matrix separately
blocks Brand Selector on P0D-009 because company/legal-entity/brand/outlet/kitchen
operating data and hierarchy are not approved. The OpenAPI baseline is also missing.

The frontend may implement the lazy route, a handwritten adapter verified against
`BrandResponse`, responsive presentation, and deterministic states. It must not issue
the production request or expose navigation until P0D-009, session permission/scope
loading, and the OpenAPI baseline are approved. The `brandSelector` flag therefore
defaults to false and direct navigation fails closed.

The response does not contain outlet count, permitted-scope presentation, or an
“all brands” authorization signal. Those values must not be inferred.
