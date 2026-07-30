# Module README: `security`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.security` (SKB §6.4).

## Purpose

Authentication mapping, authorization, RBAC, permissions, access scopes, security admin APIs.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.security` |
| **Source tree** | `src/main/java/com/ikal/ops/security/` |
| **MVP status** | Active MVP — substantially implemented |
| **SKB authority** | SKB §6.4, §9, §16, §31.3 |

## Owns

AppUser, UserIdentity, PasswordCredential, OtpVerification, RefreshToken, PasswordResetToken, Role, Permission, AccessScope, UserRole, UserAccessScope, PermissionService, SecurityConfig, security admin controllers

Local passwords are hashed through the centralized BCrypt service at strength 12 before a
`PasswordCredential` is created or rotated. Raw passwords are never passed to repositories.

Refresh tokens are SHA-256 hashed by the token-store service before persistence or lookup. Only the
64-character lowercase hash is stored; raw refresh-token values never reach repositories.

OTP values are salted with BCrypt before challenge persistence. Verification compares the presented
OTP against the encoded hash; raw OTP values never reach repositories or database columns.

## API surface

GET/POST/PATCH under /api/v1/security/* (users, roles, scopes)

## Database

app_users, user_identities, password_credentials, otp_verifications, refresh_tokens, password_reset_tokens, roles, permissions, role_permissions, access_scopes, user_roles, user_access_scopes

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
security/
  domain/
  repository/
  service/
  api/
  dto/
  mapper/
  event/
```

Optional when needed: `policy/`, `validation/`, `command/`, `query/`, `integration/` (SKB §6.5).

## Tests

security unit and integration tests; permission/scope tests

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
