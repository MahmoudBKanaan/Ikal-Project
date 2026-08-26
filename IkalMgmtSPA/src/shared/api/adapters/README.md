# API adapters

Handwritten adapters translate generated transport types into feature-facing domain or
UI models. They may normalize presentation concerns but cannot invent permissions,
scope, lifecycle state, totals, publication state, or other server-authoritative data.

Adapters import generated artifacts; generated artifacts never import adapters.
UI and feature modules import this directory, never `@shared/api/generated`.

- `generated-operations.ts` expands generated `operationId` values into request
  paths and re-exports `GeneratedSchema<Name>` for reviewed transport DTOs.
