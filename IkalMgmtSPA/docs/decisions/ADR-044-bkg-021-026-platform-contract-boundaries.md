# ADR-044 — BKG-021–026 Platform Contract Boundaries

Status: PROPOSED  
Date: 2026-07-30  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)

## Decision

- Treat Settings as distributed, permissioned contracts. Reuse the implemented
  current-session projection and never create a fake monolithic settings endpoint.
  Missing company, MFA/session inventory, preferences/templates, safe integration
  health, privacy, defaults, and support projections remain blocked.
- Treat the Orders backend as authoritative for filters, pagination, lifecycle,
  valid actions, totals, and refresh semantics. Existing frontend polling does not
  prove an approved backend polling/realtime contract.
- Do not expose audit/security exports unless P0D-019 retains and approves them with
  explicit permissions, bounds, masking, audit, expiry, and secure delivery.
- Keep production file workflows disabled until approved object-storage signing and
  malware-scanning adapters provide authentic scan states and failure handling.
- Provider-neutral notification ports are not production adapters. Keep production
  WhatsApp/SMS/email/notification delivery disabled until P0D-018 approves providers,
  credentials, templates, monitoring, retries, privacy, and incident behavior.
- Standardize pagination/filter/sort incrementally per resource. Do not claim a
  universal contract while affected endpoints remain unbounded or inconsistent.

## Consequences

- BKG-021 and BKG-022 are `PARTIAL`.
- BKG-023, BKG-024, and BKG-025 are `BLOCKED`.
- BKG-026 is `PARTIAL`.
- Feature flags remain default-off wherever the required backend capability is
  unavailable.
- Named owner and reviewer assignments, frozen OpenAPI, approvals, and verification
  evidence remain required before closure.
- No tests were executed at the user's direction.
