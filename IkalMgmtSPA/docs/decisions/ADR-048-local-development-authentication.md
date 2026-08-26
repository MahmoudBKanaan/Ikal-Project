# ADR-048: Local development authentication

Status: Superseded by KB v3.1 authentication foundation

The earlier cookie-local password flow is no longer the canonical development
decision. Development uses Keycloak realm `ikal-dev` at
`http://localhost:18080/realms/ikal-dev`, Authorization Code + PKCE S256, and the
public `ikal-management-spa` client discovered from `/api/v1/runtime-config`.

Port 18080 is the dedicated local identity port. Port 8081 remains reserved for the
Luqma Expo/Metro development server so both clients can run together.

The backend session endpoint remains authoritative for INTERNAL/ACTIVE status,
permissions, and scopes. Cookie-local behavior is retained only as the explicitly
local `test-adapter`; it cannot be selected in development, staging, or production.
Management SPA has no customer/applicant OTP authentication route.
