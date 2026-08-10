# ADR-027: Roles projection and assignment gap

## Status

Proposed.

## Context

The backend implements role list/create/update and the permission catalogue with
exact permissions. `RoleResponse` contains role metadata only, while
`PermissionResponse` contains catalogue metadata. No role-detail permission
assignments, assigned-user count, scope type, duplicate operation or impact
projection exists in these responses.

## Decision

Register private lazy `/security/roles`, use strict page-specific adapters, and keep
role read, role manage and permission-catalogue read guards independent. Key role and
catalogue reads by company, legal entity, brand, outlet and kitchen.

Keep `rolesManagement` off and navigation absent until frozen OpenAPI, session/scope
integration and the missing assignment/detail projection are approved. Backend
`403`/safe `404` remains authoritative.

## Consequences

The safe route and contract foundation can be tested. Full editor behavior and live
navigation remain blocked instead of exposing a role screen that implies unsupported
permission assignments or impact data.
