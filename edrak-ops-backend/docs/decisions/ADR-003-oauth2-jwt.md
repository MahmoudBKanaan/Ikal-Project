# ADR-003: Use OAuth2/OIDC JWT Authentication

## Status

Accepted

## Context

The backend must support secure authentication for multiple SPAs and privileged operational users.

## Decision

Use OAuth2/OIDC with JWT access tokens and Spring Security OAuth2 Resource Server.

## Consequences

Positive:

- Standard authentication model.
- SPA-compatible bearer token flow.
- External identity provider can enforce MFA and account policy.
- Backend can focus on authorization, scopes, and audit.

Tradeoffs:

- Backend must map identity provider subjects to internal users.
- JWT claims must not replace backend permission and scope resolution.
- Test profile must avoid requiring real identity provider connectivity.
