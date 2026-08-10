# ADR-048: Use backend local authentication for SPA development

- Status: Accepted
- Date: 2026-08-01
- Decision owner: Project owner
- Scope: Local and development environments only
- Related: P0D-004, AUTH-001–AUTH-008, BKG-001, BKG-028

## Context

The backend already implements a development `LOCAL_PASSWORD` identity flow and can
establish a server-side Spring Security session. The Management SPA needs a working
local integration path now, while the production OAuth2/OIDC provider, client
registration, redirects, PKCE, MFA, recovery, refresh, and revocation policy remain
unapproved.

Implementing a provisional production OIDC flow would invent security and deployment
contracts. The local database and seeded identities are disposable and isolated from
staging and production.

## Decision

Local and development Management SPA execution uses:

1. `POST /api/v1/auth/login` with the backend `LOCAL_PASSWORD` identity.
2. Backend verification of the adaptive password hash and INTERNAL account status.
3. A server-side Spring Security session established only when the backend local/dev
   profile enables cookie sessions.
4. A browser session cookie sent with `credentials: include`; the SPA does not receive,
   persist, log, or place access/refresh tokens in URLs or browser storage.
5. `GET /api/v1/auth/session` as the authoritative current-user, permission, and scope
   bootstrap after login and on protected-route refresh.
6. `XSRF-TOKEN` is read from the browser cookie and returned as `X-XSRF-TOKEN` on
   POST, PATCH, PUT, and DELETE requests.
7. Anonymous protected-route requests redirect to `/auth/login`; an authenticated
   user on an authentication or foundation route is sent to the first enabled route
   permitted by the backend session.
8. Backend authorization as final for every route and action.

The public SPA configuration is `VITE_AUTH_MODE=local-cookie`. Runtime validation
rejects that mode for staging or production. Those environments use
`VITE_AUTH_MODE=disabled` until a separate production identity ADR is accepted and
implemented.

No local OIDC server, issuer, client registration, callback route, PKCE exchange, or
browser bearer-token implementation is required for this development phase.

## Security boundaries

- Local authentication is permitted only with fake/resettable development data.
- It must never be exposed on a public or production origin.
- Passwords remain request-only and must not enter logs, analytics, fixtures, URLs, or
  persistent frontend storage.
- The seeded administrator remains an INTERNAL backend account; roles, permissions,
  scopes, status, and MFA exemption are server-owned.
- CORS allows only the documented local origins with credentials and the approved
  content, locale, CSRF, request/correlation, and idempotency headers. Cookie sessions
  retain CSRF protection for non-exempt authenticated mutations.
- Logout, terminal session failure, permission loss, and scope loss clear frontend
  caches and in-memory state.

## Consequences

- Developers can test the Management SPA end to end without a production identity
  provider.
- Production authentication remains deliberately unavailable rather than simulated.
- P0D-004 is resolved only for local/development. Production OIDC and the privileged
  MFA/step-up decision remain release blockers.

## Activation evidence

- SPA development API origin: `http://localhost:8080`.
- SPA development auth mode: `local-cookie`.
- Backend profile: `dev`, with cookie sessions enabled.
- A successful login must be followed by a successful session bootstrap returning an
  ACTIVE INTERNAL user and backend-derived permissions/scopes.
