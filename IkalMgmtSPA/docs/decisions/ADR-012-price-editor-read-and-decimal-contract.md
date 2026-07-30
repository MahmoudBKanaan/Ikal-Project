# ADR-012: Price Editor read and exact-decimal contract

Status: Proposed

The KB marks Price Editor READY, but the backend HTTP API exposes only price creation.
Service methods are not frontend contracts. In addition, `BigDecimal` may serialize as
a JSON number, conflicting with the KB rule that authoritative money never use browser
floating point.

Register the lazy UUID route behind `priceEditor`, default false. Do not request,
prefetch, display, calculate, or mutate prices until a permission/scope-filtered read
contract exists in frozen OpenAPI and represents amounts as exact decimal strings.
`menu.read` gates reads; `menu.manage` independently gates mutations. Backend
authorization remains final.
