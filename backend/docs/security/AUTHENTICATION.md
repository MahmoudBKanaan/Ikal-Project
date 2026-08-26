# Authentication

This document defines the SKB v3 authentication contract for Ikal Operations Server.
Authorization rules are documented separately in [Access Policy](ACCESS_POLICY.md).

## Trust boundary

The backend is an OAuth2/OIDC JWT resource server for the Management SPA. The browser
uses Authorization Code with PKCE and the identity provider owns credentials, password
changes and authentication sessions. Local development runs a self-hosted Keycloak
realm; the SPA never posts a Management user password to an Ikal login endpoint.

Authentication proves an identity. It never makes client claims authoritative for:

- internal user/customer/employee/applicant IDs;
- roles, permissions, access scopes, or CEO/system-admin status;
- prices, payment/order state, HR/recruitment decisions, or other business state.

Those values are resolved and enforced by backend services from trusted persistence.

## Identity model

One internal `AppUser` represents a person/system regardless of login method. Separate
`UserIdentity` records attach login providers to that user.

Supported provider values are:

- `LOCAL_PASSWORD`
- `GOOGLE`
- `APPLE`
- `SAUDI_MOBILE`
- `WHATSAPP_OTP`

Supported user types are `INTERNAL`, `CUSTOMER`, `EMPLOYEE`, `APPLICANT`, and `SYSTEM`.
User type is server-owned and must not be selected or elevated by a login request.

An identity is bound by provider plus provider subject. Verified email/phone values may
support matching, but email or display name alone must not replace the provider’s stable
subject. Identity linking must prevent one provider identity from being attached to
multiple users and must never silently merge accounts.

## Bearer JWT validation

Protected requests send:

```http
Authorization: Bearer <access-token>
```

The resource server validates, at minimum:

- signature against keys from the trusted issuer;
- exact configured issuer (`OIDC_ISSUER_URI`);
- required API audience (`OIDC_AUDIENCE`);
- expiration, not-before, and required time claims;
- nonblank subject;
- supported token structure and algorithm/provider policy.

Tokens for another audience are rejected even when signed by the trusted issuer. The
raw JWT, signature, authorization header, and sensitive claims must never appear in
logs, audit payloads, exceptions, or API responses.

The JWT subject is mapped to an internal user. Permissions and scopes are loaded from
the backend; role/scope claims supplied by a client or identity provider do not bypass
backend assignment and access policy.

Spring method-security authorities are projected from those backend-owned effective
permissions during JWT authentication. Keycloak roles are not business authorization.

## Management user provisioning

`POST /api/v1/security/internal-users` is the administrator-controlled orchestration
boundary. The backend authenticates to Keycloak with a confidential, least-privilege
service account, creates an enabled identity with a temporary password and mandatory
`UPDATE_PASSWORD` action, then persists the Ikal user, stable provider subject, and
initial company scope. Roles and narrower scopes are assigned explicitly afterward.

If Ikal persistence rolls back, transaction completion invokes compensating deletion
of the newly created Keycloak identity. The service-account secret is backend-only and
must come from secret-managed deployment configuration. It is never returned to the
SPA or stored in the Ikal database. Provider conflicts fail closed and do not create a
second backend user.

## Authentication endpoints

Authentication endpoints use the standard `ApiResponse` envelope, validation, safe
localized errors, request/correlation IDs, and abuse controls.

| Endpoint | Authentication | Implemented purpose |
| --- | --- | --- |
| `POST /api/v1/auth/register` | Anonymous | Register an allowed local-password account through server policy. |
| `POST /api/v1/auth/login` | Anonymous | Authenticate an internal/local-password identity and return safe MFA/reset requirements. |
| `POST /api/v1/auth/customer/login` | Anonymous | Authenticate a customer local-password identity and return safe customer context. |
| `POST /api/v1/auth/otp/request` | Anonymous | Create a short-lived Saudi mobile OTP challenge. |
| `POST /api/v1/auth/otp/verify` | Anonymous | Verify the Saudi mobile challenge and return a safe customer login result. |
| `POST /api/v1/auth/otp/whatsapp/request` | Anonymous | Create a short-lived WhatsApp OTP challenge. |
| `POST /api/v1/auth/otp/whatsapp/verify` | Anonymous | Verify the WhatsApp challenge and return a safe customer login result. |
| `POST /api/v1/auth/password-reset/request` | Anonymous | Start reset without revealing whether an account exists. |
| `POST /api/v1/auth/password-reset/confirm` | Anonymous | Validate the reset challenge, replace the password hash, and revoke sessions/tokens as required. |
| `POST /api/v1/auth/refresh` | Anonymous with refresh credential | Rotate a valid opaque refresh credential. |
| `POST /api/v1/auth/logout` | Anonymous with refresh credential | Revoke the presented refresh credential safely and idempotently. |
| `POST /api/v1/auth/oauth/google` | Bearer authenticated | Verify a Google ID token and attach that identity to the current user. |
| `POST /api/v1/auth/oauth/apple` | Bearer authenticated | Verify an Apple ID token/nonce and attach that identity to the current user. |

The local password and OTP responses currently do **not** mint an API access JWT. Token
issuance remains an identity-provider integration boundary. Do not extend these DTOs to
return self-signed access tokens without a reviewed architecture/security decision.

For the Management SPA local/development flow, a successful INTERNAL local-password
login may establish a server-side Spring Security session when
`ikal.security.cookie-sessions-enabled=true`. The browser receives only the session
cookie and subsequently calls `GET /api/v1/auth/session`; permissions and scopes are
always loaded from backend persistence. Staging and production must not enable this
development flow merely to bypass the unresolved production identity decision.

Google/Apple endpoints are identity-attachment operations in the current codebase, not
anonymous social-login token exchange. A future anonymous social-login flow must be a
separate reviewed contract with account-linking, nonce/state, enumeration, and takeover
protections.

## Email and password

- Passwords are accepted only over HTTPS outside local isolated development.
- Store only an adaptive encoded password hash in `PasswordCredential`; never plaintext,
  reversible encryption, raw history, or password hints.
- Login lookup requires the verified `LOCAL_PASSWORD` identity and active account.
- Responses use generic authentication failure messages and do not reveal whether the
  email exists, the identity is unverified, or the password was wrong.
- Failed attempts are counted and can lock login temporarily. Successful authentication
  resets the failure state and records the login time.
- Password reset challenges are single-purpose, short-lived, rate-limited, and
  single-use. Reset invalidates applicable refresh credentials.
- Password values/hashes must never enter audit metadata, structured logs, events,
  analytics, OpenAPI examples, or error details.

Registration must not permit the requester to choose privileged user type, roles,
permissions, access scopes, account status, MFA bypass, or company ownership.

## Saudi mobile and WhatsApp OTP

OTP handling follows these rules:

- Normalize Saudi phone numbers for lookup/rate-limit keys while preserving approved
  display values separately.
- Generate cryptographically strong unpredictable values.
- Store only the OTP hash; never store or log the plaintext OTP.
- Bind each challenge to phone, purpose, expiry, attempt counter, and relevant request
  context.
- Supported purposes are constrained (for example `LOGIN`, `REGISTER`,
  `PASSWORD_RESET`, and `PHONE_VERIFY`). Clients cannot invent purposes.
- Expire challenges quickly, enforce maximum verification attempts, and consume a
  challenge once verification succeeds.
- Rate-limit requests and verification by phone, IP, device/user context when available,
  and challenge ID.
- Do not reveal whether a phone belongs to an account.
- Delivery-provider failures return safe integration errors and never return the OTP in
  production responses.

WhatsApp is a delivery channel, not proof by itself. Only successful verification of
the server-created hashed challenge establishes the phone identity.

## Google and Apple identity verification

Provider ID tokens are trusted only after server-side verification.

Google verification requires the trusted Google issuer, signature/JWK, configured
`GOOGLE_OAUTH_CLIENT_ID` audience, subject, and time claims.

Apple verification requires the trusted Apple issuer/signature/JWK, a configured value
from `APPLE_OAUTH_CLIENT_IDS`, subject/time claims, and the expected nonce where the flow
uses one.

Never accept provider subject, email, “verified” state, or profile data directly from a
client without verifying the signed provider token. Do not persist provider ID/access
tokens as identity records or log them. Linking an already-linked provider identity to
another account is rejected and audited where required.

## Refresh credentials and logout

Refresh credentials are high-value secrets:

- Generate opaque cryptographically random values.
- Persist only a hash with user, issue/expiry, status, and revocation metadata.
- Rotate on every successful refresh and revoke the previous value atomically.
- Detect replay of rotated/revoked credentials and revoke the affected token family or
  session according to policy.
- Revoke on logout, password reset, account disablement, or security response where
  required.
- Never log, audit, or expose stored refresh-token hashes.

The current refresh endpoint rotates the backend refresh credential; it does not weaken
the rule that API access JWTs must come from the trusted issuer.

## MFA for privileged users

Privileged internal users must complete MFA. Supported enrollment method values are
`TOTP` and `WEBAUTHN`.

The MFA enforcement filter evaluates the trusted token authentication method/context
and backend user requirement before protected internal access. A client-supplied
`mfa=true` field is never trusted. MFA enrollment, recovery, reset, and bypass are
sensitive operations requiring explicit permission, re-authentication, and audit.

Customer MFA may be introduced by policy, but it must not dilute the mandatory
privileged workforce requirement.

## Account status and login risk

Only `ACTIVE` users may authenticate. `DISABLED` users remain denied even if a token or
password would otherwise validate. Account disablement and security response revoke
applicable refresh credentials and are audited.

Login protection combines:

- endpoint rate limits for internal/customer/social login;
- per-account failure thresholds and temporary locks;
- OTP request/verify limits;
- safe client-IP and user-agent context;
- security events for failures, suspicious login, lockout, OTP abuse, refresh replay,
  identity linking, and privileged authentication changes.

Forwarded IP headers are ignored unless the application is behind an approved proxy
that overwrites them and trusted-header handling is enabled.

## Sessions, cookies, and CSRF

Bearer JWT stateless operation is the default. When
`COOKIE_SESSIONS_ENABLED=false`, the backend does not create browser authentication
sessions and CSRF is disabled because credentials are supplied explicitly in the
Authorization header.

If cookie sessions are enabled:

- CSRF protection is mandatory for state-changing requests;
- session/authentication cookies must be Secure, HttpOnly, and appropriately SameSite;
- the SPA sends the issued CSRF token using the configured header/cookie pattern;
- CORS origins are exact allowlisted origins, never wildcard credentialed origins;
- logout invalidates server session state and related refresh credentials.

Enabling cookie sessions is an architecture/deployment choice, not a client toggle.

## Authentication errors

- `401` means authentication is missing or untrusted.
- `403` means an authenticated identity lacks authorization or required MFA.
- `429` means a login/OTP abuse threshold was exceeded.
- Provider/dependency failures use a safe integration/availability response without
  leaking provider payloads or internal exception details.

Errors are localized through the standard envelope. They must not reveal whether an
email/phone exists, which credential check failed, whether an applicant/customer is
registered, raw token claims, lockout internals useful to attackers, or secret values.

## Auditing and logging

Audit/security events are created by trusted services, not controllers. Record the
actor/user when known, action category, safe target identifier, timestamp, request and
correlation IDs, safe IP/user-agent context, outcome, and non-sensitive reason code.

Never record:

- passwords or hashes;
- OTP values or hashes;
- bearer, provider ID/access, reset, or refresh tokens/hashes;
- cookies, authorization headers, private keys, client secrets, or credential
  references that reveal secret material;
- full provider payloads or unnecessary customer/employee/applicant PII.

## Client integration

Clients must use Authorization Code with PKCE or another provider-approved public-client
flow for access-token acquisition. Mobile/SPA clients cannot safely hold a confidential
client secret. Store mobile tokens only in platform secure storage; avoid browser
`localStorage` for high-value long-lived credentials.

Clients handle `401` by following the approved refresh/re-authentication flow and must
not retry credentials indefinitely. They handle `403` as an authorization/MFA outcome,
not by changing local role claims.

## Environment configuration

Required identity-related variables are documented in the root README:

- `OIDC_ISSUER_URI` and `OIDC_AUDIENCE`
- `GOOGLE_OAUTH_CLIENT_ID`
- `APPLE_OAUTH_CLIENT_IDS`
- `COOKIE_SESSIONS_ENABLED`
- login/OTP rate-limit and lock-duration variables

The Management SPA does not require a local OIDC provider during the current
development phase. Its documented local flow uses `LOCAL_PASSWORD` and the backend
server-side session. Production issuer, client IDs, signing keys, client secrets, and
provider credentials remain deferred to a separate approved production identity
decision and must never be committed.

## Authentication change checklist

Before merging an authentication change, verify:

1. The flow has an explicit trusted issuer/provider and stable subject binding.
2. Tokens, passwords, OTPs, and secrets are never persisted/logged in plaintext.
3. Enumeration, brute force, replay, fixation, account linking, and takeover risks are
   covered.
4. Customer and workforce flows cannot cross user-type or scope boundaries.
5. MFA is enforced for privileged internal access without client-controlled bypass.
6. Refresh rotation, revocation, logout, password reset, and account disablement remain
   consistent.
7. Errors are safe/localized and security/audit events contain no secret material.
8. Unit, integration, abuse, JWT validation, rate-limit, and access-policy tests cover
   both success and failure paths.
9. OpenAPI excludes sensitive schemas/examples and accurately identifies anonymous
   versus bearer-authenticated endpoints.
