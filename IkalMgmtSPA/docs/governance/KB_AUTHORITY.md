# IFM implementation authority

## Adopted authority

**IKAL Unified Canonical Knowledge Base v3.1**, including both v3.1 addenda, is the
sole implementation authority for the Ikal Foods Management SPA (IFM).

- Version: **3.1**
- Document date: **15 August 2026**
- Canonical file: `/Knowledge Base.txt`
- SHA-256: `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`
- Adoption decision: [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md)
- Adoption date: **2026-08-19**
- Repository record: [docs/governance/KB_AUTHORITY.md](../../../docs/governance/KB_AUTHORITY.md)

The file is immutable evidence. Corrections or replacements require a new version,
new digest, and an ADR that identifies the superseded version. Do not silently replace
the text while retaining the same version label.

IKAL Management SPA KB v1.0 and [ADR-046](../decisions/ADR-046-adopt-ifm-kb-v1.md) are
historical. See [HISTORICAL_IFM_SCOPE.md](HISTORICAL_IFM_SCOPE.md).

## v3.1 addenda in IFM scope

- **Brand home hero carousels** (IFM-21 `/content`): 1–10 images, 4970:2297 ±1%,
  PNG/JPEG/WebP, maximum 10 MB, after private upload and malware scan.
- **Canonical Saudi city and neighborhood catalogue**: address writes require
  `cityId` and `neighborhoodId`; delivery still requires coordinates and a service
  area.

## Authority order

Implementers apply sources in this order:

1. Approved Ikal business decisions and applicable professionally validated law,
   regulation, contracts, tax, employment, payment, privacy, and retention rules.
2. Knowledge Base v3.1, including both addenda.
3. Accepted ADRs that specialize or resolve an explicit KB conflict without weakening
   a higher authority.
4. Implemented and tested backend behavior, migrations, and frozen OpenAPI contracts.
5. Supporting backend documentation.
6. UI prompts and visual sources, for visual intent only.

## Local-dev scope

Every IFM screen and module documented in v3.1 (section 37 IFM-01–IFM-48, plus the
hero-carousel addendum on IFM-21) is in local-dev implementation scope. Older
post-MVP / quarantine labels are historical. A missing contract is a defect, not an
exclusion.

Feature flags may fail closed while a contract is unimplemented. They must not be used
to declare a v3.1 capability out of scope.

## Mandatory deviation process

Any proposed departure from the KB requires an ADR **before implementation**. The ADR
must identify the exact KB requirement, rationale, authority, owner, approver, date,
security/privacy/financial/API/UI/data/operations impact, compatibility, verification,
and rollback or forward-fix path.

Until the ADR is accepted by an authorized approver, the implementation must fail
closed. A pull request may not silently invent or broaden permissions, scopes,
contracts, financial behavior, lifecycle transitions, providers, legal text,
retention, feature activation, or sensitive-data handling.

Release evidence must include this KB digest and the accepted ADR index. Unversioned
ZIP files, screenshots, local folders, or filenames such as `latest` are not release
authority.
