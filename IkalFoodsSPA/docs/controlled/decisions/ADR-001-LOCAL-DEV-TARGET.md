# ADR-001: Replace Production Completion Target with Local Dev Operationality

- Status: Approved / Adopted
- Owner: Product Owner
- Decision date: 2026-08-01
- Approval source: User-directed revised actions A-001 through A-012
- Supersedes: Production completion as the current implementation target
- Preserves: Production release governance and declaration artifacts for later production work

## Context

The controlled documentation initially included production-oriented completion and release artifacts. The current implementation objective is a working local system, not a production-readiness claim. The revised action list also reuses A-001 through A-007 with new meanings.

## Decision

1. `Local Dev Operational` is the current final completion target.
2. Production evidence and completion templates remain controlled but are inactive future-stage gates.
3. The current meanings of A-001 through A-012 are defined in `LOCAL-DEV-BASELINE-001`.
4. Earlier documents containing those action identifiers retain their historical text, but those action-number annotations are legacy references and no longer define the current action register.

## Compatibility impact

Existing frozen route, navigation, non-goal, traceability, ownership, change-control, and tracker records remain valid unless this decision expressly narrows their current completion gate. No route or privacy boundary is expanded.

## Required evidence

Local completion must pass `LOCAL-DEV-001` against real local backend APIs with fake, resettable development data.
