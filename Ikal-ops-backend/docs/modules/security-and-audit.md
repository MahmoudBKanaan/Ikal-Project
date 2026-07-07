# Security and Audit Modules

## Purpose

Provide authentication mapping, authorization, role/permission management, access scopes, and audit event persistence.

## Main Entities

- AppUser
- Role
- Permission
- RolePermission
- UserRole
- AccessScope
- UserAccessScope
- AuditEvent
- SecurityEvent

## Access Policy

- `security.user.read`
- `security.user.manage`
- `security.role.read`
- `security.role.manage`
- `security.permission.read`
- `security.permission.manage`
- `security.scope.read`
- `security.scope.manage`

## Audit Requirements

Audit role changes, user role changes, scope changes, sensitive reads, exports, and privileged access failures where appropriate.
