# ADR-041 — BKG-005–009 Contract Boundaries

Status: PROPOSED  
Date: 2026-07-30  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)

## Decision

- BKG-006 may use the implemented `MenuItemPrice` model and `menu.read` /
  `menu.manage` authority. Add list/detail/effective/update/deactivate HTTP operations,
  exact decimal-string responses, optimistic versions and safe 409 overlap/stale
  conflicts.
- BKG-005 remains blocked. Existing modifier/specification entities do not contain all
  requested ordering/lifecycle/currency fields, and no approved decision authorizes a
  migration or lifecycle invention.
- BKG-007 remains removed from MVP navigation and default-off. P0D-006 has not activated
  offers, and the coupon module is quarantined.
- BKG-008 remains blocked. Existing customer/address services do not establish the
  exact permissions, masking, consent/risk projection, lifecycle approval or retention
  rules required for a privacy-safe consolidated management contract.
- BKG-009 remains removed from MVP navigation and default-off. An internal blacklist
  entity/service is not approval for a production HTTP contract; P0D-006, reason
  taxonomy, permissions, scope, review and retention remain unresolved.

## Consequences

No permission, financial rule, risk model, retention period or lifecycle state is
invented. Source validation was not executed at the user's direction. Feature flags
remain false.
