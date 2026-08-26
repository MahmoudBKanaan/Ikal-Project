# ADR-051: Generic completeness operations are temporary

- **Status:** Accepted
- **Date:** 2026-08-19
- **Decision owner:** Backend technical lead
- **Approver:** IFM technical lead
- **Related tasks/contracts:** ADR-049, ADR-050, KB §§29, 61, 63
- **Register:** [contracts/reports/generic-completeness.json](../../../contracts/reports/generic-completeness.json)

## Context and conflict

`IfmCompletenessController` serves KB management paths by reading and writing
`management_documents` rows (V171). `IfmSupportController` serves other management
paths with JDBC, empty lists, or hardcoded maps, except company and blacklist which
call real domain services from the wrong controller.

Those URLs match or approximate KB §61 families. Treating them as the owning
aggregates would violate KB §63 (no fake implementation or state shortcut in an
active module) and ADR-050 (generic UI/API is not domain completion).

## Authority

1. Knowledge Base v3.1, including both addenda.
2. ADR-049 (scope) and ADR-050 (completion boundary).
3. This ADR.

## Decision

1. Every operation on `IfmCompletenessController`, every generic/JDBC/stub operation
   on `IfmSupportController`, and every `management_documents` family is
   **`temporary-local-dev`**. It is **not final**. `final: false` in the register.
2. ADR-051 is the explicit approval of that temporary status for local-dev IFM
   completeness shims only. Production and domain-complete claims are forbidden.
3. Each such operation is mapped to the KB owning module and aggregate in
   `generic-completeness.json`. Disposition is either:
   - `migrate-to-domain` — replace the shim with the aggregate (un-quarantine the
     package if needed); or
   - `relocate-controller` — domain service already exists; move the mapping out of
     `IfmSupportController`.
4. Shared migration steps in the register are mandatory. Keep the KB method/path.
   Remove the generic mapping in the same change as the domain controller.
5. IFM `OpsModuleRuntimePage` over these URLs is not IFM screen completion.

No new generic family may be added to `management_documents` or these controllers
without updating the register and naming the target aggregate.

## Consequences

- Security and authorization: shims that check a permission still lack exact-scope
  resource resolution. Domain migration must add it.
- Privacy: JDBC customer child lists bypass domain masking/DTOs and must move.
- Financial/accounting: journal/payroll/wallet shims are not ledgers.
- Data and migration: `management_documents` is not a source of business truth.
- API: URL stability is required where the KB path is already used.
- UI: generic ops lists stay `backend-blocked` in the IFM status inventory until
  the domain controller exists.
- Operations: outbox retry via raw SQL is not the integration worker.

## Alternatives considered

- Treat completeness URLs as the domain API: rejected (KB §63).
- Delete the shims immediately: rejected; local-dev IFM would lose listed families
  before domain modules exist. Temporary status is explicit instead.
- Leave company/blacklist on IfmSupportController: rejected; relocate.

## Rollout and recovery

Work module-by-module using the register. After each family is migrated, regenerate
`generic-completeness.json` and confirm that family is absent. Do not expand
`ManagementDocumentService` READ/WRITE permission maps except to delete entries.

## Evidence

- [generic-completeness.json](../../../contracts/reports/generic-completeness.json)
- [GENERIC_COMPLETENESS_RISK.md](../../../backend/docs/architecture/GENERIC_COMPLETENESS_RISK.md)
