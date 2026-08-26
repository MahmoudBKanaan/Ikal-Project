# Scope boundary

Owns effective server-provided scopes and selected safe scope identifiers. A scope
change must clear server-state caches before rendering data for the new scope.

Scope types and records come from generated typed constants
(`pnpm scopes:generate` → `generated/`, consumed through `scope-catalogue.ts`).
Unknown types and non-UUID resource IDs fail closed.
