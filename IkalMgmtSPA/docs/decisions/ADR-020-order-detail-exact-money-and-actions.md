# ADR-020: Order Detail exact money and action policy

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-18-001–SCR-18-005

## Conflict

The implemented `GET /api/v1/orders/{id}` management projection is scoped and returns
immutable item/modifier snapshots, but Java `BigDecimal` values serialize as JSON
numbers. The IFM KB requires exact decimal strings at the browser boundary. The
projection also does not return server-valid transition actions, so the browser cannot
safely determine which action is valid from the response state.
The cancellation endpoint accepts no reason even though the IFM contract requires
one. The detail response also omits payment state, status history, audit references,
and a privacy-minimal customer/fulfillment projection.

## Decision

Implement a strict handwritten detail adapter and responsive presentation, but keep
`orderDetail` disabled. The adapter rejects numeric money and never derives valid
actions from status. Backend authorization and safe not-found behavior remain final.

Activation requires a versioned OpenAPI operation whose money fields are decimal
strings and whose detail response provides server-valid actions or a separately
approved action-policy operation.
Cancellation remains hidden until the backend accepts and audits an approved reason
payload.

## Consequences

- The route, metadata, direct-refresh matching, permission model, five-level scoped
  query key, and responsive detail presentation can be tested now.
- The functional route makes no request while disabled.
- IFM-BE-015 owns the missing contract work.
