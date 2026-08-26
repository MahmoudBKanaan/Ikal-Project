# IFM Architecture

> **HISTORICAL (delivery-boundary scope) — not current implementation scope.**
>
> The “Delivery boundary” section below recorded the pre-v3.1 MVP split. Knowledge Base
> **v3.1** is the sole implementation scope. See
> [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and
> [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md).
>
> Architecture, authority-boundary, and module-layout rules in this file remain in
> force except where they exclude a v3.1 capability.

## Product shape

IFM is a desktop-first, mobile-friendly internal management SPA. Desktop layouts are
the primary productivity experience; supported management workflows must remain usable
on smaller screens through responsive reflow, appropriate navigation, readable content,
and touch-safe controls. See
[ADR-001](../decisions/ADR-001-desktop-first-mobile-friendly.md).

## Authority boundary

The SPA presents server data and collects operator intent. It never becomes the source
of truth for:

- effective permissions or access scopes;
- resource visibility or field-level sensitivity;
- lifecycle and workflow transitions;
- order or payment state;
- prices, discounts, tax, fees, refunds, or totals;
- publication state for public content;
- audit events or security events.

Frontend route guards, hidden controls, calculated previews, cached values, and feature
flags are usability mechanisms only. Every protected read and mutation must be
authorized and validated by the backend.

## Contract conflicts

Any conflict involving a contract or observable behavior requires an ADR before the
production behavior is changed. Follow the conflict process in
[DECISIONS.md](../decisions/DECISIONS.md). Until resolved, fail closed: do not expose
data, expand permissions, charge or refund money, alter financial truth, publish
content, or advance a workflow.

## Delivery boundary

**Historical MVP wording (not current local-dev scope):** only active MVP capabilities
backed by an implemented, permissioned server contract may appear as functional
production features. See [MVP_FEATURE_FLAGS.md](MVP_FEATURE_FLAGS.md).

**Current local-dev scope:** Knowledge Base v3.1 D-004. Every documented IFM
capability is in implementation scope. Unimplemented contracts fail closed until
fixed; they are not out of scope. Production launch still requires the evidence in
the [MVP definition of done](../quality/MVP_DEFINITION_OF_DONE.md) and remains
separate from local-dev operationality (KB Part XIV).

The Management SPA **transformation boundary** — frontend work, backend dependencies,
generated contracts, local providers, production-hardening exclusions, named owners,
and the rule that generic UI work is not domain completion — is
[ADR-050](../decisions/ADR-050-ifm-transformation-boundary.md).

An IFM release is not launchable until every P0 criterion in the
[MVP definition of done](../quality/MVP_DEFINITION_OF_DONE.md) has objective evidence
and approval.

## Source architecture

| Path                       | Ownership                                                                |
| -------------------------- | ------------------------------------------------------------------------ |
| `src/app`                  | Composition providers and the narrow, non-persisted safe app-state store |
| `src/routes`               | Route declarations, lazy imports, and route loading/error boundaries     |
| `src/features/<feature>`   | Domain UI, queries, adapters, and workflows behind a public `index.ts`   |
| `src/shared/ui`            | Accessible, direction-safe, domain-neutral primitives                    |
| `src/shared/api`           | Generated contracts, handwritten adapters, and query infrastructure      |
| `src/shared/auth`          | Session coordination and logout boundaries                               |
| `src/shared/permissions`   | Effective backend-provided permission presentation                       |
| `src/shared/scope`         | Effective scopes, scope selection, and cache-clearing coordination       |
| `src/shared/localization`  | Arabic/English direction and presentation formatting                     |
| `src/shared/forms`         | Accessible forms and non-authoritative client validation                 |
| `src/shared/files`         | Private upload/download lifecycle and transient object URLs              |
| `src/shared/observability` | Privacy-safe diagnostics and correlation IDs                             |

Features may use shared modules but cannot depend on the app composition layer. A
feature exposes stable exports through `src/features/<feature>/index.ts`; another
feature cannot import its `internal/` path. ESLint, TypeScript aliases, and
dependency-cruiser enforce these directions.

## API boundary

`src/shared/api/generated` is reserved for reproducible OpenAPI output and cannot
depend on handwritten code. `src/shared/api/adapters` contains reviewed handwritten
translations from transport contracts to domain/UI models. Feature and UI code must
consume adapters or feature public interfaces, not generated internals. No generated
contract is claimed until P0D-017 is approved.

## Routing and loading

Every product route is declared under `src/routes` and loaded with `React.lazy`.
Each lazy boundary supplies an accessible, non-sensitive loading state. Feature
modules must not register hidden routes as a side effect. Disabled capabilities are
absent from route configuration and navigation, not merely visually hidden.

The current wildcard route intentionally exposes only the foundation screen; it does
not imply approval for an MVP workflow. Route-specific error and authorization
boundaries will be added with each approved route contract.

## State model

TanStack Query owns server state. Query responses are never copied into Zustand or
another global UI store. Mutations reconcile from server responses or invalidation;
client state cannot become authoritative for permission, scope membership, workflow
state, totals, publication, audit, or security records.

The Zustand app store is intentionally not persisted. It contains locale, navigation
presentation, selected scope IDs, and non-sensitive feature flags. Only the allowlisted
`ar`/`en` locale value is written separately as a browser preference; no other store
field is serialized.
Credentials, user profiles, permission payloads, business entities, personal data,
signed URLs, query results, and mutation results are prohibited. Logout and effective
scope changes must cancel and clear the query client before rendering the next scope.

See [data ownership and cache policy](DATA_OWNERSHIP_AND_CACHE.md).
