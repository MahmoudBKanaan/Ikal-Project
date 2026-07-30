# Order Lifecycle

This document defines the SKB v3 lifecycle contract for customer, guest, management,
kitchen, and platform orders. The backend is the authority for order ownership,
availability, pricing, payment verification, routing, and status.

## Aggregate and order types

`Order` is the lifecycle aggregate. It owns its current status and authoritative totals.
`OrderItem` and `OrderItemModifier` preserve the bilingual names and prices selected at
order time. `OrderStatusHistory` is the append-only record of every accepted transition.

Supported order types are:

- `PICKUP`
- `DELIVERY`
- `DINE_IN`
- `DRIVE_THROUGH`
- `PLATFORM_DELIVERY`

Order type affects delivery fees, required outlet/kitchen context, routing, and valid
completion path. It is chosen at creation and must not be changed to bypass rules.

## Creation and placement

Customer identity is derived from the authenticated user; the request cannot select a
different customer. Guest orders store only the validated contact snapshot required to
fulfil that order. External platform orders enter through the integration inbox and
idempotent payload-processing flow, then use the same internal pricing and creation
rules.

Before persistence, the backend:

1. resolves the active brand, sales channel, outlet, and kitchen/routing context;
2. validates item, outlet, kitchen, modifier, specification, and branch availability;
3. reads current menu prices and server-validated discounts, tax, and delivery fee;
4. computes subtotal and grand total using server-owned money rules;
5. ignores or rejects client-supplied price, discount, tax, fee, total, payment status,
   customer ID, and lifecycle status fields;
6. stores immutable English/Arabic item and modifier snapshots;
7. creates a `DRAFT`, then places it only through the trusted placement operation.

`DRAFT -> PLACED` assigns the server timestamp `placedAt`. A placed order is the accepted
business submission. Draft repricing is internal only; after placement, menu edits or
price changes must not alter snapshots or historical totals.

## Status model

The standard preparation path is:

```text
DRAFT -> PLACED -> ACCEPTED -> SENT_TO_KITCHEN -> PREPARING -> READY
                                                                  |
                       non-delivery -------------------------------+-> COMPLETED
                                                                  |
                       delivery -> OUT_FOR_DELIVERY ---------------+-> COMPLETED

DRAFT | PLACED | ACCEPTED -> CANCELLED
COMPLETED -> REFUND_REQUESTED -> REFUNDED
```

| Status | Meaning |
| --- | --- |
| `DRAFT` | Server-created aggregate that may still undergo trusted internal setup/pricing |
| `PLACED` | Customer, guest, or integration order submitted with `placedAt` |
| `ACCEPTED` | Operations accepted the order after availability/routing checks |
| `SENT_TO_KITCHEN` | Accepted order dispatched to its assigned kitchen |
| `PREPARING` | Kitchen production started |
| `READY` | Production finished and order awaits pickup/service/delivery dispatch |
| `OUT_FOR_DELIVERY` | Delivery or platform-delivery order dispatched |
| `COMPLETED` | Fulfilment completed; terminal except for refund workflow |
| `CANCELLED` | Order cancelled before production; terminal |
| `REFUND_REQUESTED` | Authorized refund workflow opened for a completed order |
| `REFUNDED` | Trusted payment refund completed; terminal |

No endpoint may accept an arbitrary target status. Each command names one transition,
loads the current aggregate, checks the expected source status, and fails closed for
replays or invalid transitions unless that command explicitly defines idempotency.

## Transition rules

### Accept

Only `PLACED -> ACCEPTED` is valid. The service requires `orders.order.accept` at an
applicable legal-entity, brand, outlet, kitchen, or explicitly approved company scope.
It rechecks active outlet status and available kitchen routing. A stale placed order
must not be accepted if operations can no longer fulfil it.

### Send to kitchen

Only `ACCEPTED -> SENT_TO_KITCHEN` is valid. An assigned, eligible kitchen is required.
The service validates outlet/kitchen status and BrandKitchen routing before dispatch.
The minimal MVP operations board may use order state plus a kitchen transition hook;
a full production-ticket module is not required unless operations start it.

### Preparing and ready

`SENT_TO_KITCHEN -> PREPARING -> READY` is controlled by kitchen/management permissions
and the assigned kitchen scope. Kitchen users may perform only permitted operational
transitions. They cannot reprice the order or modify subtotal, discount, delivery fee,
tax, grand total, currency, payment state, or immutable line snapshots.

### Delivery and completion

Only `DELIVERY` and `PLATFORM_DELIVERY` may transition `READY -> OUT_FOR_DELIVERY`.
Those types must be out for delivery before completion. `PICKUP`, `DINE_IN`, and
`DRIVE_THROUGH` complete from `READY`. Completion may publish domain/outbox events for
notifications and later inventory, accounting, CRM, loyalty, and analytics consumers;
those integrations do not move the state outside the Order service.

### Cancellation

Cancellation is allowed only from `DRAFT`, `PLACED`, or `ACCEPTED`. Management requires
`orders.order.cancel` plus resource scope. A customer cancellation request first proves
the order belongs to that authenticated customer; under the MVP policy it performs the
same guarded transition and records reason `CUSTOMER_REQUEST`. Guest or platform
cancellation requires its separately authorized/idempotent channel flow.

Once production begins, ordinary cancellation is invalid. Any financial reversal is a
Payment/Refund workflow, not a forced order status edit.

### Refund

Only `COMPLETED -> REFUND_REQUESTED` is valid. The refund service checks permission,
scope, order/payment relationship, amount/currency, and provider state. Only trusted
provider verification or a verified webhook may approve the refund and move
`REFUND_REQUESTED -> REFUNDED`. A client can neither claim paid/refunded status nor call
an entity setter to change it.

## Payment relationship

Order and payment lifecycles are related but distinct. `PaymentService` alone owns
payment verification and payment-status changes. Payment capture must be based on the
provider API or a signature-verified webhook. Order services may require an acceptable
server-verified payment state for the applicable operation, but controllers and clients
must not synchronize the two aggregates by directly editing either status.

The provider, webhook, reconciliation, and refund contract is documented in
[Payment Integration](../payment/PAYMENT_INTEGRATION.md).

## History, audit, and events

Every successful status change writes an `OrderStatusHistory` record containing
`orderId`, `fromStatus`, `toStatus`, nullable `changedBy`, safe reason, and `changedAt`.
History is append-only and is written in the same transaction as the order mutation.
Failed validation, permission, scope, or state checks must not create a successful
history entry.

Services also create audit events for status transitions, cancellations, and refund
actions. Audit metadata uses safe identifiers and reason codes, not customer notes,
contact PII, payment payloads, or secrets. See
[Audit Logging](../../security/AUDIT_LOGGING.md).

Useful customer notifications are triggered from domain events after service-owned
transitions, not controller logic. Async integration points use the outbox. Consumers
must be idempotent because delivery may be at least once.

## Access and API surface

Customer endpoints are self-scoped:

- `GET /api/v1/customer/orders`
- `POST /api/v1/customer/orders`
- `GET /api/v1/customer/orders/{id}`
- `POST /api/v1/customer/orders/{id}/cancel-request`

Management endpoints require authentication, exact permission, and applicable company,
legal-entity, brand, outlet, or kitchen scope:

- `GET /api/v1/orders`
- `GET /api/v1/orders/{id}`
- `POST /api/v1/orders/{id}/accept`
- `POST /api/v1/orders/{id}/send-to-kitchen`
- `POST /api/v1/orders/{id}/ready`
- `POST /api/v1/orders/{id}/complete`
- `POST /api/v1/orders/{id}/cancel`

Preparing, out-for-delivery, and refund transitions are service capabilities and require
dedicated endpoints only when exposed by the approved API scope. Searches must be
scope-safe in the query itself and return safe not-found/access-denied behavior for an
inaccessible ID. Customer responses never expose another customer's order or internal
management data.

## Concurrency and reliability

Orders are mutable aggregates and use optimistic locking. A concurrent transition must
produce one committed state/history pair; stale writers fail rather than overwrite a
newer state. External platform order IDs and inbox event IDs are deduplicated. Retrying
an external message must not create a second order, charge, history row, audit record,
or outbox effect for the same logical command.

## Verification checklist

Tests should prove:

1. server pricing ignores/rejects client prices, totals, and payment state;
2. availability, modifier, specification, outlet, and kitchen validation;
3. immutable bilingual line/modifier snapshots and historical totals;
4. every allowed transition and every disallowed source/target combination;
5. delivery-only dispatch and order-type-specific completion paths;
6. customer self-access and customer cancellation ownership;
7. management permission plus legal-entity/brand/outlet/kitchen scope isolation;
8. kitchen users cannot change financial totals or payment state;
9. one append-only history and required audit event per committed transition;
10. failed transitions create neither successful history nor audit claims;
11. payment capture/refund can affect order payment/refund flow only through trusted services;
12. notifications originate from domain events and async effects use the outbox;
13. duplicate platform payloads/inbox events remain idempotent;
14. optimistic-lock conflicts cannot produce contradictory lifecycle records.
