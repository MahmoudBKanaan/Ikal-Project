# IFM HTTP transport contract

## Single transport

All IFM network operations use `HttpTransport`. Feature code cannot call `fetch`
directly. The transport owns base-URL resolution, a 15-second default timeout,
caller cancellation, credentials policy, authorization injection, localization,
request tracing, bounded retry, refresh serialization, rate-limit windows, envelope
parsing, failure mapping, and privacy-safe diagnostic events.

The base URL is configuration, and operation paths are same-backend absolute paths.
`operationKey` is a stable code constant for diagnostics/rate limiting; it must never
contain URLs, identifiers, search terms, or personal data. Logging exposes only event
kind, operation key, attempt number, and HTTP status. It never records headers, tokens,
cookies, bodies, query strings, response payloads, or personal data.

## Session strategy gate

The transport accepts one `SessionTransportStrategy`, which exclusively owns
credentials mode, authorization header application, and refresh execution. The
default strategy is anonymous with `credentials: omit`. No protected IFM strategy is
selected until P0D-004 approves bearer, cookie, or BFF architecture and CSRF behavior.

The shared `RefreshQueue` is single-flight: concurrent 401 responses await the same
refresh promise and retry once only after a successful refresh. A failed refresh maps
to `unauthenticated`. The queue does not define token placement, persistence, cookie
policy, or the refresh endpoint.

## Retry policy

- GET, HEAD, and OPTIONS may make at most three total attempts for network/timeout or
  5xx failures, with bounded exponential delay.
- Mutations make one attempt by default.
- A mutation may retry only when the operation is approved as idempotent and supplies
  its contract-required idempotency key.
- 401 may replay once after successful serialized refresh because authorization failed
  before an accepted operation; no repeated refresh loop is allowed.
- 409 and unknown mutation outcomes are returned for explicit reconciliation, never
  blindly replayed.
- 429 records the operation-specific `Retry-After` window and blocks repeated actions
  locally until it expires. It does not treat the disabled UI as server authorization.

## Shared failure-state contract

| HTTP/network condition | State                    | Required presentation/recovery                                            |
| ---------------------- | ------------------------ | ------------------------------------------------------------------------- |
| 401                    | `unauthenticated`        | Controlled refresh once, then session-expired handling                    |
| 403                    | `permission-denied`      | Do not infer or expand permission                                         |
| 404                    | `not-found-or-concealed` | Preserve enumeration-safe ambiguity                                       |
| 409                    | `conflict`               | Refresh/reconcile server state; no blind replay                           |
| 422                    | `validation`             | Use safe backend field/general errors                                     |
| 429                    | `rate-limited`           | Respect `Retry-After`; disable the repeated operation until expiry        |
| 5xx                    | `server-error`           | Bounded safe retry only; otherwise recoverable server-error state         |
| Network unavailable    | `offline`                | Preserve unsent user intent safely; do not imply success                  |
| Client timeout         | `timeout`                | Treat mutation outcome as unknown unless backend reconciliation proves it |
| Caller abort           | `cancelled`              | Silent/intentional cancellation where appropriate                         |
| Invalid envelope       | `contract-error`         | Fail closed and retain only safe returned support identifiers             |

Failures retain parsed backend `ApiError`/`ApiMeta` when valid. Error state never
changes backend semantics.

## Request and support identifiers

Each network attempt sends a UUID `X-Request-Id`; all attempts in one logical operation
share a locally generated correlation UUID. The correlation header is sent for
same-origin operation or when an approved deployment explicitly enables the corrected
CORS contract; it is currently omitted for cross-origin IFM traffic. Only IDs actually
returned by the backend response header or envelope are eligible for a support
reference. Locally generated values are never represented as server-recorded evidence.

Cross-origin correlation propagation and final user-facing support wording remain
blocked by [ADR-002](../decisions/ADR-002-browser-correlation-header-cors.md) and
P0D-016.
