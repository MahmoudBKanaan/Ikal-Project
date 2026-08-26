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
| [014](ADR-014-offers-editor-post-mvp-quarantine.md) | Offers Editor post-MVP quarantine | Superseded | 2026-07-30 | SCR-12-001–SCR-12-007; ADR-049 |
| [015](ADR-015-loyalty-settings-post-mvp-quarantine.md) | Loyalty Settings post-MVP quarantine | Superseded | 2026-07-30 | SCR-13-001–SCR-13-006; ADR-049 |
| [016](ADR-016-customer-list-readiness-and-scope.md) | Customer List readiness and scope | Proposed | 2026-07-30 | SCR-14-001–SCR-14-005 |
| [017](ADR-017-customer-detail-contract-gap.md) | Customer Detail contract gap | Proposed | 2026-07-30 | SCR-15-001–SCR-15-005 |
| [018](ADR-018-blacklist-scope-and-http-contract.md) | Blacklist scope and HTTP contract | Proposed | 2026-07-30 | SCR-16-001–SCR-16-005 |
| [019](ADR-019-orders-board-exact-money-and-projection.md) | Orders Board exact money and projection | Proposed | 2026-07-30 | SCR-17-001–SCR-17-006 |
| [020](ADR-020-order-detail-exact-money-and-actions.md) | Order Detail exact money and action policy | Proposed | 2026-07-30 | SCR-18-001–SCR-18-005 |
| [021](ADR-021-delivery-board-post-mvp-quarantine.md) | Delivery Board post-MVP quarantine | Superseded | 2026-07-30 | SCR-19-001–SCR-19-004; ADR-049 |
| [022](ADR-022-complaints-contract-and-workflow-gate.md) | Complaints contract and workflow gate | Proposed | 2026-07-30 | SCR-20-001–SCR-20-004 |
| [023](ADR-023-public-content-contract-gaps.md) | Public Content contract gaps | Proposed | 2026-07-30 | SCR-21-001–SCR-21-005 |
| [024](ADR-024-brands-management-contract-gate.md) | Brands Management contract gate | Proposed | 2026-07-30 | SCR-22-001–SCR-22-005 |
| [025](ADR-025-storage-locations-post-mvp-quarantine.md) | Storage Locations post-MVP quarantine | Superseded | 2026-07-30 | SCR-23-001–SCR-23-004; ADR-049 |
| [026](ADR-026-users-projection-and-activation-gate.md) | Users projection and activation gate | Proposed | 2026-07-30 | SCR-24-001–SCR-24-004 |
| [027](ADR-027-roles-projection-and-assignment-gap.md) | Roles projection and assignment gap | Proposed | 2026-07-30 | SCR-25-001–SCR-25-004 |
| [028](ADR-028-permission-scopes-catalogue-and-assignment-gap.md) | Permission Scopes catalogue and assignment gap | Proposed | 2026-07-30 | SCR-26-001–SCR-26-006 |
| [029](ADR-029-hiring-post-detail-and-lifecycle-gap.md) | Hiring Post detail and lifecycle gap | Proposed | 2026-07-30 | SCR-27-001–SCR-27-007 |
| [030](ADR-030-applications-list-pii-and-search-boundary.md) | Applications List PII and search boundary | Proposed | 2026-07-30 | SCR-28-001–SCR-28-007 |
| [031](ADR-031-application-detail-pii-cv-authorization.md) | Application Detail PII and CV authorization | Proposed | 2026-07-30 | SCR-29-001–SCR-29-020 |
| [032](ADR-032-employee-list-scope-and-pagination.md) | Employee List scope and pagination boundary | Proposed | 2026-07-30 | SCR-30-001–SCR-30-007 |
| [033](ADR-033-employee-detail-sensitive-scope.md) | Employee Detail sensitive scope | Proposed | 2026-07-30 | SCR-31-001–SCR-31-005 |
| [034](ADR-034-employee-form-mutable-fields-and-permissions.md) | Employee Form mutable fields and permissions | Proposed | 2026-07-30 | SCR-32-001–SCR-32-003 |
| [035](ADR-035-salary-profile-post-mvp-quarantine.md) | Salary Profile post-MVP quarantine | Superseded | 2026-07-30 | SCR-33-001–SCR-33-005; ADR-049 |
| [036](ADR-036-hire-workflow-orchestration-gap.md) | Hire Workflow orchestration gap | Proposed | 2026-07-30 | SCR-34-001–SCR-34-005 |
| [037](ADR-037-termination-workflow-contract-gap.md) | Termination Workflow contract gap | Proposed | 2026-07-30 | SCR-35-001–SCR-35-004 |
| [038](ADR-038-hr-requests-scope-and-list-contract.md) | HR Requests scope and list contract | Proposed | 2026-07-30 | SCR-36-001–SCR-36-004 |
| [039](ADR-039-audit-events-sensitive-projection-and-scope.md) | Audit Events sensitive projection and scope | Proposed | 2026-07-30 | SCR-37-001–SCR-37-006 |
| [040](ADR-040-bkg-001-004-backend-contracts.md) | BKG-001–004 backend contracts | Proposed | 2026-07-30 | BKG-001–004 / IFM-BE-001 / IFM-BE-005 |
| [041](ADR-041-bkg-005-009-contract-boundaries.md) | BKG-005–009 contract boundaries | Proposed | 2026-07-30 | BKG-005–009 / IFM-BE-007–009/012/013 |
| [042](ADR-042-bkg-010-016-contract-boundaries.md) | BKG-010–016 contract boundaries | Proposed | 2026-07-30 | BKG-010–016 / IFM-BE-017/018/022/023/025–030 |
| [043](ADR-043-bkg-017-020-workflow-report-boundaries.md) | BKG-017–020 workflow/report boundaries | Proposed | 2026-07-30 | BKG-017–020 / IFM-BE-032/033/035/038 |
| [044](ADR-044-bkg-021-026-platform-contract-boundaries.md) | BKG-021–026 platform contract boundaries | Proposed | 2026-07-30 | BKG-021–026 / IFM-BE-014/039 |
| [045](ADR-045-bkg-027-030-edge-contract-boundaries.md) | BKG-027–030 edge contract boundaries | Proposed | 2026-07-30 | BKG-027–030 / P0D-004/P0D-016/P0D-017 |
| [046](ADR-046-adopt-ifm-kb-v1.md) | Adopt IKAL Management SPA KB v1.0 | Superseded | 2026-08-01 | Governance P0-1 / REL-014; ADR-049 |
| [047](ADR-047-canonical-product-aliases.md) | Resolve canonical product aliases | Accepted | 2026-08-01 | IFM-DEC-001 / Product P0-3 |
| [048](ADR-048-local-development-authentication.md) | Backend local authentication for SPA development | Accepted | 2026-08-01 | P0D-004 / Identity P0-5 |
| [049](ADR-049-adopt-kb-v3-1.md) | Adopt Knowledge Base v3.1 as IFM implementation scope | Accepted | 2026-08-19 | Tech-lead baseline; supersedes ADR-046 |
| [050](ADR-050-ifm-transformation-boundary.md) | Management SPA transformation boundary | Accepted | 2026-08-19 | Tech-lead baseline; ADR-049 |
| [051](ADR-051-generic-completeness-temporary.md) | Generic completeness operations are temporary | Accepted | 2026-08-19 | ADR-049/050; management_documents |
| [052](ADR-052-vertical-slice-milestones.md) | Vertical-slice IFM delivery milestones | Accepted | 2026-08-19 | ADR-049/050; KB §§62–65 |

Status values are `Proposed`, `Accepted`, `Rejected`, `Deprecated`, and `Superseded`.
Only an authorized owner/approver may move a decision to `Accepted`.
