# ADR-026: Users projection and activation gate

## Status

Proposed.

## Context

The implemented backend exposes `GET /api/v1/security/users` with
`security.user.read`, user create/update/role assignment with
`security.user.manage`, and scope assignment with `security.scope.manage`.
`UserResponse` also contains identity records and raw contact fields. The repository
does not contain an approved frozen staging OpenAPI snapshot, and IFM session/scope
bootstrap remains a launch dependency.

## Decision

Register a private lazy `/security/users` route and define an independent permission
guard for each backend permission. Adapt the backend management projection into a
page-specific immutable row that masks email/phone and excludes identity records.
Key every read by company, legal entity, brand, outlet and kitchen.

Keep `usersManagement` disabled and omit navigation until the frozen OpenAPI,
authenticated session projection and scope integration are available. Backend
authorization remains final; inaccessible resources use safe `403/404` behavior.

## Consequences

The route, view model and authorization boundaries can be tested without exposing
security persistence entities. Live API activation, navigation and functional E2E
remain blocked rather than creating a dead or weakly authorized screen.
