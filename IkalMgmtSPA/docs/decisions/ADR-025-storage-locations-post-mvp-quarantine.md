# ADR-025: Storage Locations post-MVP quarantine

## Status

Accepted for the current inactive frontend boundary.

## Context

The screen inventory labels `/storage-locations` READY, but the approved MVP boundary
classifies storage locations and inventory as post-MVP. The reviewed backend/OpenAPI
snapshot exposes no approved entity, operation, permission, lifecycle, relationship,
or scope contract for the screen.

## Decision

Register a private lazy route so direct-refresh behavior is deterministic, but keep
the `inventory` feature flag off and omit all navigation. The route fails closed with
no API request or persistent state. No permission name or operational DTO is inferred.
All future query keys must contain company, legal entity, brand, outlet, and kitchen.

Activation requires an approved product decision plus implemented and frozen backend
contracts. If only location administration is activated, the UI must not imply stock,
movement, procurement, or other full inventory capabilities.

## Consequences

SCR-23-001 and the scope-key foundation can be completed safely. SCR-23-002 and
SCR-23-003 remain blocked rather than fabricating contracts or permissions.
