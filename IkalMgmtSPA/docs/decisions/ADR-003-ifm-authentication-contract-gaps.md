# ADR-003: IFM Authentication Contract Gaps

- Status: Proposed
- Date: 2026-07-29
- Tasks: AUTH-001, AUTH-004, AUTH-005, P0D-004, P0D-005

## Conflict

The KB requires WhatsApp OTP for privileged IFM authentication. The implemented
`/api/v1/auth/otp/whatsapp/verify` endpoint returns `CustomerLoginResponse`, which has
no `userType`, MFA evidence or internal session result. The email/password login
response also returns identity/challenge state but no access credential. Refresh and
logout require a refresh token in the JSON body, while the approved browser credential
mechanism is still undecided.

## Safe interim behavior

Typed clients exist, but IFM rejects the customer OTP response because it cannot prove
an `INTERNAL` identity. Refresh/logout wiring remains disabled until P0D-004 selects
bearer, secure cookie or BFF behavior. No token is persisted in browser storage.

## Required decision/backend work

Approve the session architecture and add an internal OTP/MFA completion contract that
issues or establishes the approved authenticated session. Define logout-all, session
listing/revocation, inactivity and absolute-expiry contracts under P0D-004/P0D-005.
