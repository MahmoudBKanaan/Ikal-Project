# Architecture decision index

Use [ADR-TEMPLATE.md](ADR-TEMPLATE.md) for every new architecture, contract, or
production-behavior decision. ADR numbers are immutable and sequential. A superseded
record remains in the repository and links to its replacement.

| ADR                                                      | Title                                        | Status   | Date       | Related decision/task        |
| -------------------------------------------------------- | -------------------------------------------- | -------- | ---------- | ---------------------------- |
| [001](ADR-001-desktop-first-mobile-friendly.md)          | Desktop-first, mobile-friendly IFM           | Accepted | 2026-07-29 | DEC-001                      |
| [002](ADR-002-browser-correlation-header-cors.md)        | Browser correlation header and CORS contract | Proposed | 2026-07-29 | API-006, P0D-016             |
| [003](ADR-003-ifm-authentication-contract-gaps.md)       | IFM authentication contract gaps             | Proposed | 2026-07-29 | AUTH-001, AUTH-004, AUTH-005 |
| [004](ADR-004-ifm-whatsapp-otp-identity-contract.md)     | IFM WhatsApp OTP identity contract           | Proposed | 2026-07-29 | SCR-03-003, P0D-005          |
| [005](ADR-005-otp-masked-destination-contract.md)        | OTP masked destination contract              | Proposed | 2026-07-29 | SCR-03-021                   |
| [006](ADR-006-dashboard-projection-contract.md)          | IFM dashboard projection contract            | Proposed | 2026-07-29 | SCR-04-002–SCR-04-020        |
| [007](ADR-007-brand-selector-readiness-conflict.md)      | Brand Selector readiness/scope conflict      | Proposed | 2026-07-29 | SCR-05-001–SCR-05-007        |
| [008](ADR-008-legal-entity-selector-readiness.md)        | Legal Entity Selector readiness/scope gate   | Proposed | 2026-07-29 | SCR-06-001–SCR-06-007        |
| [009](ADR-009-branch-selector-activation.md)             | Branch Selector activation gate              | Proposed | 2026-07-29 | SCR-07-001–SCR-07-006        |
| [010](ADR-010-menu-list-activation.md)                   | Menu List activation and brand scope         | Proposed | 2026-07-29 | SCR-08-001–SCR-08-005        |
| [011](ADR-011-item-editor-activation.md)                 | Item Editor activation and authority split   | Proposed | 2026-07-29 | SCR-09-001–SCR-09-004        |
| [012](ADR-012-price-editor-read-and-decimal-contract.md) | Price Editor read and decimal contract       | Proposed | 2026-07-29 | SCR-10-001–SCR-10-004        |

| [013](ADR-013-modifier-editor-management-contract.md) | Modifier Editor management contract | Proposed | 2026-07-30 | SCR-11-001–SCR-11-004 |
| [014](ADR-014-offers-editor-post-mvp-quarantine.md) | Offers Editor post-MVP quarantine | Proposed | 2026-07-30 | SCR-12-001–SCR-12-007 |
| [015](ADR-015-loyalty-settings-post-mvp-quarantine.md) | Loyalty Settings post-MVP quarantine | Accepted | 2026-07-30 | SCR-13-001–SCR-13-006 |
| [016](ADR-016-customer-list-readiness-and-scope.md) | Customer List readiness and scope | Proposed | 2026-07-30 | SCR-14-001–SCR-14-005 |
| [017](ADR-017-customer-detail-contract-gap.md) | Customer Detail contract gap | Proposed | 2026-07-30 | SCR-15-001–SCR-15-005 |
| [018](ADR-018-blacklist-scope-and-http-contract.md) | Blacklist scope and HTTP contract | Proposed | 2026-07-30 | SCR-16-001–SCR-16-005 |
| [019](ADR-019-orders-board-exact-money-and-projection.md) | Orders Board exact money and projection | Proposed | 2026-07-30 | SCR-17-001–SCR-17-006 |
| [020](ADR-020-order-detail-exact-money-and-actions.md) | Order Detail exact money and action policy | Proposed | 2026-07-30 | SCR-18-001–SCR-18-005 |

Status values are `Proposed`, `Accepted`, `Rejected`, `Deprecated`, and `Superseded`.
Only an authorized owner/approver may move a decision to `Accepted`.
