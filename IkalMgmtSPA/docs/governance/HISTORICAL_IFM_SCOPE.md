# Historical IFM scope documents

**Status:** Historical inventory  
**Current authority:** Knowledge Base **v3.1**, including both v3.1 addenda  
**Canonical file:** `/Knowledge Base.txt`  
**SHA-256:** `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`  
**Adoption:** [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md), [repository KB authority](../../../docs/governance/KB_AUTHORITY.md)

These documents defined IFM implementation scope under IKAL Management SPA KB v1.0
and the pre-v3.1 MVP/post-MVP split. They are retained as source evidence. They must
not be used to exclude a v3.1 capability from local-dev work.

A missing backend contract, permission, seed, or client integration is a defect
against v3.1, not an accepted scope exclusion.

| Document | Previous scope claim | Disposition |
| --- | --- | --- |
| `IKAL_Management_SPA_Knowledge_Base_v1.0.docx` (path `/IkalMgmtSPA/…`; binary not in tree) | IFM implementation authority | Historical. Last recorded SHA-256 `7058e074837b7c59161abd6896a981bedf70e1010ca12dcb77f9ea4efda79d11`. See [HISTORICAL_IFM_KB_V1.md](HISTORICAL_IFM_KB_V1.md). |
| [ADR-046](../decisions/ADR-046-adopt-ifm-kb-v1.md) | Adopted IFM KB v1.0 | Superseded by ADR-049 |
| [ADR-014](../decisions/ADR-014-offers-editor-post-mvp-quarantine.md) | Offers Editor out of MVP | Historical for scope. Fail-closed until the v3.1 contract exists is defect mitigation only. |
| [ADR-015](../decisions/ADR-015-loyalty-settings-post-mvp-quarantine.md) | Loyalty Settings post-MVP | Historical for scope |
| [ADR-021](../decisions/ADR-021-delivery-board-post-mvp-quarantine.md) | Delivery Board post-MVP | Historical for scope |
| [ADR-025](../decisions/ADR-025-storage-locations-post-mvp-quarantine.md) | Storage locations / inventory post-MVP | Historical for scope |
| [ADR-035](../decisions/ADR-035-salary-profile-post-mvp-quarantine.md) | Salary / payroll post-MVP | Historical for scope |
| [DEC-005](../decisions/DECISIONS.md) | MVP-only functional features | Historical for scope |
| [P0D-006 / P0D-007](../decisions/P0_PRODUCT_DECISION_GATES.md) | Offers/blacklist undecided; confirmed post-MVP navigation | Historical for scope |
| [MVP feature flags](../architecture/MVP_FEATURE_FLAGS.md) | Post-MVP capability list as out of implementation | Historical for scope. Flags may remain fail-closed technical gates. |
| [Architecture delivery boundary](../architecture/README.md) | Only active MVP capabilities | Historical for scope |
| [Screen/API/permission matrix](../planning/SCREEN_API_PERMISSION_MATRIX.md) | `POST-MVP` / `SCOPE REVIEW` as out of IFM | Historical for scope classification |
| [Backend dependency board](../planning/BACKEND_DEPENDENCY_BOARD.md) | Post-MVP blocked as out of IFM | Historical for scope classification |
| [Release milestones](../planning/RELEASE_MILESTONES.md) | Post-MVP excluded from MVP acceptance as scope | Historical for scope. Local-dev delivery is [VERTICAL_SLICE_MILESTONES.md](../planning/VERTICAL_SLICE_MILESTONES.md) (ADR-052). |
| [MVP definition of done](../quality/MVP_DEFINITION_OF_DONE.md) | DONE-007 post-MVP isolation as launch scope | Historical for local-dev implementation scope. Production launch gates remain separate (KB Part XIV). |
| [IFM-GOV-20260801-001 evidence](../release/RELEASE_EVIDENCE_IFM-GOV-20260801-001.md) | Recorded IFM KB v1.0 digest for that build | Frozen evidence. Later authority is v3.1; do not rewrite the recorded digest. |
| [BKG-007](../planning/backend-tickets/BKG-007-offers-scope-removal.md) | Offers removed from MVP pending P0D-006 | Historical for scope |
| [IFM-BE-009](../planning/backend-tickets/IFM-BE-009-offers-module-activation.md) | Offers blocked on P0D-006 | Historical for scope; remaining work is the contract |
| [IFM-BE-010](../planning/backend-tickets/IFM-BE-010-loyalty-settings-activation.md) | Loyalty post-MVP | Historical for scope; remaining work is the contract |
| [IFM-BE-016](../planning/backend-tickets/IFM-BE-016-delivery-module-activation.md) | Delivery post-MVP | Historical for scope; remaining work is the contract |
| [IFM-BE-020](../planning/backend-tickets/IFM-BE-020-storage-locations.md) | Storage / inventory post-MVP | Historical for scope; remaining work is the contract |
| [IFM-BE-031](../planning/backend-tickets/IFM-BE-031-salary-profile-activation.md) | Salary / payroll post-MVP | Historical for scope; remaining work is the contract |
| [Production release notes](../release/PRODUCTION_RELEASE_NOTES.md) | “post-MVP modules remain disabled” | Historical for local-dev scope; still a draft, not a production release |

Feature READMEs, IFM-BE tickets, and project-board rows that repeat the old
post-MVP split are tracking notes, not live scope. Treat them as historical when they
conflict with v3.1.
