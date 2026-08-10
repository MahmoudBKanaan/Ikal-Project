# IFM-BE-015: Order Detail contract corrections

Provide a frozen OpenAPI management operation for `GET /api/v1/orders/{orderId}` with:

- exact decimal-string subtotal, discount, delivery, tax, grand-total, unit-price,
  line-total, and modifier-delta values;
- immutable bilingual item/modifier snapshots;
- payment and fulfillment projection approved for IFM;
- server-valid transition actions for the authenticated permission/scope/state;
- cancellation reason request, validation, and audit semantics;
- payment state, status timeline, audit references, and a privacy-minimal masked
  customer/fulfillment summary;
- safe `403`/concealed `404` behavior and five-level scope enforcement;
- request/correlation metadata and representative Arabic/English contract tests.

Frontend flag: `orderDetail`, default `false`.
