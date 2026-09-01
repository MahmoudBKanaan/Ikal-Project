# Roles

Route: `/security/roles` (`roles`, private, lazy-loaded) with nested create,
detail, and editor routes. The family is gated by `rolesManagement`, which
defaults to `false` and is enabled in local-dev.

## Verified contracts

| Operation            | Path                                                            | Permission                 |
| -------------------- | --------------------------------------------------------------- | -------------------------- |
| List roles           | `GET /api/v1/security/roles`                                    | `security.role.read`       |
| Create role          | `POST /api/v1/security/roles`                                   | `security.role.manage`     |
| Role detail          | `GET /api/v1/security/roles/{id}`                               | `security.role.read`       |
| Update role          | `PATCH /api/v1/security/roles/{id}`                             | `security.role.manage`     |
| Activate role        | `POST /api/v1/security/roles/{id}/activate`                     | `security.role.manage`     |
| Deactivate role      | `POST /api/v1/security/roles/{id}/deactivate`                   | `security.role.manage`     |
| Assign permission    | `POST /api/v1/security/roles/{id}/permissions`                  | `security.role.manage`     |
| Remove permission    | `DELETE /api/v1/security/roles/{id}/permissions/{permissionId}` | `security.role.manage`     |
| Permission catalogue | `GET /api/v1/security/permissions`                              | `security.permission.read` |

Generated operation IDs only. Strict adapters expose role and permission
catalogue fields, never persistence entities. Role read, manage, and catalogue
access remain independent UI guards and never replace backend `403` or
concealed `404`.

The reserved role key is
`["security","roles",companyId,legalEntityId,brandId,outletId,kitchenId]`; the
permission key uses the same dimensions with `"permissions"`. Scope transition
must cancel requests and clear incompatible security caches.

## Routes

- `/security/roles` — role directory, search, activate/deactivate
- `/security/roles/new` — create (code is accepted once and then immutable)
- `/security/roles/:roleId` — detail, assigned permissions, lifecycle
- `/security/roles/:roleId/edit` — bilingual name update and catalogue editor

## Permission catalogue

The generated catalogue is grouped by domain, then resource, then action.
High-privilege highlighting is limited to exact codes in the approved shared
high-risk catalogue; unknown codes are never guessed to be safe or dangerous.
Assign and remove require confirmation, with a stronger privilege warning for
high-risk codes.

## Mutations and refresh

Create, update, activate, deactivate, assign, and remove use generated
contracts with `retryMode: "none"`, duplicate-submission guards, matching
company confirmation, and a deactivation reason. Role code is immutable after
create.

After any role change, scoped Roles, Permissions, and Users projections are
invalidated and the current session projection is reloaded. Navigation rebuilds
from the refreshed `effectivePermissions`. Downstream impact on other users is
unknown because the backend does not project affected sessions.

Role, permission, and assignment data must not enter URLs, persistent storage,
logs, analytics, screenshots, real-data fixtures, or stale cross-scope caches.
