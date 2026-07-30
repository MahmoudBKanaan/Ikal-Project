# ADR-002: Browser correlation header and CORS contract

- **Status:** Proposed
- **Date:** 2026-07-29
- **Decision owner:** UNASSIGNED
- **Approver:** UNASSIGNED
- **Related tasks/contracts:** API-006, P0D-016

## Context and conflict

The knowledge base requires clients and the backend to accept/return
`X-Request-Id` and `X-Correlation-Id` where valid. `RequestContextFilter` implements
both headers. The implemented browser CORS configuration, however, allowlists and
exposes only `X-Request-Id`; cross-origin IFM requests therefore cannot reliably send
or read `X-Correlation-Id`.

## Authority

The implemented backend/CORS behavior is authoritative until changed. P0D-016 also
requires approval of support labels and ID-display behavior.

## Proposed decision

Approve `X-Correlation-Id` in backend allowed and exposed CORS headers for approved IFM
origins, with bounded safe values. Until then, the SPA sends a valid UUID correlation
ID only where the browser permits it and surfaces only identifiers actually returned
by the backend. It never presents a locally generated value as recorded evidence.

## Consequences

- No credential, payload, URL query, or personal data is embedded in either identifier.
- A request UUID is generated per network attempt; one correlation UUID groups retries.
- Support UI remains blocked pending P0D-016 wording and workflow approval.
- Backend CORS and integration tests require change before cross-origin completion.

## Rollout and recovery

Expand the backend CORS contract, verify preflight and exposed response headers in
staging, then enable the support-reference UI. Removing the header remains safe because
the backend generates identifiers when absent.
