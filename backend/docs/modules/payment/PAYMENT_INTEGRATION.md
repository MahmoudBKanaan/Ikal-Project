# Payment Integration

This document defines the SKB v3 contract between Ikal, payment providers, orders, and
clients. `PaymentService` is the only trusted boundary for payment state. Browsers,
mobile apps, controllers, platform payloads, and ordinary internal callers must never
assert that money was authorized, captured, failed, cancelled, or refunded.

## Security boundary

- Use provider-hosted checkout or tokenization. Ikal never collects or stores raw card
  numbers, CVV/CVC, magnetic-stripe data, PINs, or equivalent sensitive payment data.
- Store only server-owned payment metadata and safe provider identifiers/references.
- Resolve provider API and webhook credentials from external secret management. Store
  references/configuration only, never plaintext secrets in business tables or source.
- Verify payment status with the provider API or a signature-verified trusted webhook.
- Verify a webhook signature against the exact raw request bytes before parsing or
  trusting any field.
- Enforce authentication, permission, order ownership, and exact scope for all
  customer/management payment operations.
- Audit every payment status change and refund action without sensitive payload data.

## Payment record

`Payment` stores `orderId`, method, status, amount, ISO currency, provider code,
provider payment ID, provider reference, and standard audit timestamps. Amount and
currency come from the authoritative order total. Provider references are identifiers,
not credentials, and are validated to reject card/security-code or secret-like content.

Supported payment methods are `CASH`, `CARD`, `MADA`, `APPLE_PAY`, `STC_PAY`,
`BANK_TRANSFER`, and `PLATFORM`. A provider implementation declares which methods it
supports. Adding a method does not authorize collection of payment credentials by Ikal.

## Provider abstraction

Every provider adapter implements the `PaymentProvider` contract:

| Operation | Responsibility |
| --- | --- |
| `providerCode()` | Stable, normalized provider identity |
| `createPaymentIntent(...)` | Create hosted/tokenized provider payment and return a safe checkout URL/reference |
| `verifyPayment(...)` | Fetch authoritative status, amount, currency, and provider payment ID |
| `verifyAndParseWebhook(...)` | Authenticate exact raw body, then return a normalized verified event |
| `requestRefund(...)` | Submit an idempotent provider refund and return the confirmed result |

Adapters translate provider-specific values into Ikal enums but cannot weaken domain
transitions. Provider responses must be checked for matching provider payment ID,
amount, currency, and expected state before persistence.

The registry rejects duplicate provider codes and fails closed for unknown/disabled
providers. Network calls require explicit connect/read timeouts, bounded retries only
where safe, structured error translation, and no provider response bodies in client
errors or logs.

## Intent creation

Creating an intent:

1. resolves the active authenticated customer and proves order ownership;
2. permits only an order state approved for starting payment (currently `DRAFT` or
   `PLACED`);
3. reads amount and currency from the stored order, never the request;
4. selects an enabled provider and supported method server-side;
5. persists an `INITIATED` payment with a generated Ikal payment ID;
6. calls the provider with the Ikal payment/order references and safe return URL;
7. stores the returned provider payment ID/reference and returns the hosted checkout URL.

The command schema deliberately has no `status`, `paid`, amount, currency, card number,
CVV, or provider credential field. Return URLs must be allowlisted or constructed by
trusted configuration; do not accept an arbitrary open redirect.

Intent creation and the remote call form a distributed operation. Provider requests
should carry an idempotency key based on the Ikal payment ID, and recovery must reconcile
an uncertain response instead of creating duplicate charges. Async follow-up uses the
outbox where applicable.

## Payment status lifecycle

```text
INITIATED -> AUTHORIZED -> CAPTURED -> PARTIALLY_REFUNDED -> REFUNDED
     |           |           |-------------------------------> REFUNDED
     |           |
     +-----------+-> FAILED
     +-----------+-> CANCELLED
```

| Status | Meaning |
| --- | --- |
| `INITIATED` | Local/provider intent exists; no payment success is claimed |
| `AUTHORIZED` | Provider authoritatively reserved/approved funds |
| `CAPTURED` | Provider authoritatively confirmed capture |
| `FAILED` | Provider authoritatively confirmed failure before capture |
| `CANCELLED` | Initiated/authorized payment was cancelled before capture |
| `PARTIALLY_REFUNDED` | Provider confirmed less than the captured amount refunded |
| `REFUNDED` | Provider confirmed the applicable captured amount fully refunded |

Only service methods may invoke aggregate transitions. State cannot move backward to
`INITIATED`, a failed/cancelled payment cannot become captured, and a refund cannot be
applied before capture. Duplicate confirmation of the current state is a no-op only
when identifiers, amount, currency, and trusted source remain consistent.

## Verification and capture

Interactive verification loads the company-scoped payment, enforces permission/scope,
calls `verifyPayment`, validates provider payment ID, exact decimal amount, ISO currency,
and status, then applies the legal transition. A client redirect or checkout success
page is not proof of payment.

Explicit capture similarly verifies the provider-side capture before marking local
state `CAPTURED`. If the provider uses separate authorize/capture calls, both operations
need their own idempotency and reconciliation rules. Provider timeouts are uncertain
outcomes: do not mark failed or retry a charge blindly; query the provider first.

## Webhook processing

Webhook endpoints are anonymous only at the HTTP-authentication layer; cryptographic
provider authentication is mandatory. Processing order is:

1. retain the exact transient raw bytes and required signature headers in memory;
2. resolve the provider by a trusted route/configuration value;
3. verify timestamp/replay rules and signature in constant time against the raw bytes;
4. parse a normalized provider event only after verification;
5. claim `(provider, providerEventId)` in the integration inbox and retain a body hash
   for conflict detection;
6. locate payment by provider code plus provider payment ID;
7. call the provider API and require webhook/API agreement on ID and status;
8. apply one legal transition, persist, audit, and publish/outbox follow-up atomically;
9. return a safe acknowledgement; duplicate events return the existing result without
   another transition or side effect.

Raw webhook bodies and headers are transient and must not be persisted in `payments`,
audit details, application logs, exceptions, or traces. If a restricted integration
payload store is explicitly used for operational/legal need, access and retention follow
the integration raw-payload policy and never expose secrets or cardholder data.

Invalid signatures, stale timestamps, provider/API disagreement, reused event IDs with
different hashes, and repeated probing create security events. Responses reveal no
secret, signature expectation, payment existence, or provider diagnostic.

## Failure and cancellation

Only `INITIATED` or `AUTHORIZED` can become `FAILED` or `CANCELLED`. A trusted provider
result drives the transition. Local technical failures and provider timeouts do not
prove payment failure. Reconciliation must distinguish an unavailable provider from an
authoritative failed transaction.

## Refund workflow

Refund request and approval are separate privileged actions:

1. the request targets a `CAPTURED` payment and accessible completed order;
2. the amount is positive, in payment currency, and does not exceed refundable captured
   value after prior refunds;
3. Order moves `COMPLETED -> REFUND_REQUESTED` through Order service;
4. approval requires `orders.refund.approve` and exact resource scope;
5. the provider refund request carries a stable idempotency key;
6. Ikal validates provider refund ID, amount, currency, and result;
7. Payment becomes `PARTIALLY_REFUNDED` or `REFUNDED` only after trusted confirmation;
8. the Order becomes `REFUNDED` only for the full-refund outcome;
9. request, approval, provider submission, completion, and state changes are audited.

Never infer refund completion from request acceptance alone. An asynchronous provider
result remains pending until a verified API response/webhook confirms it. Retried
approval must resolve the original provider operation rather than submit a second refund.

## Order and integration boundaries

Payment and Order are separate aggregates. Payment services may invoke explicit Order
services/transitions, but no controller, provider adapter, or webhook parser directly
sets order state. See [Order Lifecycle](../order/ORDER_LIFECYCLE.md).

Provider callbacks and retryable side effects use inbox/outbox infrastructure. Inbox
deduplication prevents repeated provider events; outbox records durable async effects.
Neither replaces the payment audit event. Consumers must be idempotent under at-least-
once delivery.

## Logging, audit, and data handling

Audit status changes with payment/order IDs, old/new state, trusted source, amount and
currency where necessary, and safe reason codes. Do not audit checkout URLs, raw
webhooks, signatures, access tokens, card data, CVV, bank credentials, secret-manager
paths, or verbose provider payloads. Follow [Audit Logging](../../security/AUDIT_LOGGING.md).

Mask provider identifiers from public/customer responses unless required for support.
Use request/inbox/outbox IDs for correlation. Production logs and metrics use provider
code and safe outcome categories, not customer PII or unbounded provider error text.

## Verification checklist

Tests should prove:

1. intent amount/currency/order/customer are server-derived and scoped;
2. client paid/status/card/CVV/sensitive fields are rejected or impossible to bind;
3. unsupported/duplicate/disabled provider registrations fail closed;
4. provider IDs, amount, currency, and legal transition must agree on verification;
5. raw-body signature, missing/invalid/stale signature, and replay protections;
6. webhook/API disagreement cannot mutate payment state;
7. duplicate inbox events produce no duplicate audit/outbox/state effects;
8. capture/failure/cancellation transitions accept only trusted provider truth;
9. timeout/unknown outcomes remain reconcilable and are not falsely marked failed;
10. refund permission, scope, order state, cumulative amount, and idempotency;
11. partial versus full refund updates Payment and Order correctly;
12. all sensitive actions create redacted audit/security events;
13. raw payloads, secrets, checkout URLs, card data, and CVV never persist or log;
14. concurrent verification/webhook/refund processing cannot produce double effects.

