# Authentication and session boundary

The Management SPA uses the public Keycloak Authorization Code + PKCE flow.
`GET /api/v1/runtime-config` supplies the issuer, public client ID, endpoints,
and required S256 method. No client secret or access/refresh token is stored in
browser storage.

After callback exchange, `GET /api/v1/auth/session` is the only authority for
user type, account status, permissions, and scopes. Token claims never grant UI
access. Refresh is single-flight; failed recovery cancels requests, clears
private caches and scope state, and renders the revoked-session state.

Logout revokes the backend session, clears all private browser state, and then
uses the validated issuer logout endpoint. Cookie-local authentication exists
only in the explicitly local `test-adapter` mode. Customer/applicant OTP is not
part of Management SPA authentication and `/auth/otp` is not registered.
