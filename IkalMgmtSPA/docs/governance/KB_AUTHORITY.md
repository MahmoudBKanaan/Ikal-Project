# IFM implementation authority

## Adopted authority

`IKAL_Management_SPA_Knowledge_Base_v1.0.docx` is the adopted implementation
authority for the Ikal Foods Management SPA (IFM).

- Version: **1.0**
- Repository path: `/IkalMgmtSPA/IKAL_Management_SPA_Knowledge_Base_v1.0.docx`
- SHA-256: `7058e074837b7c59161abd6896a981bedf70e1010ca12dcb77f9ea4efda79d11`
- Adoption decision: [ADR-046](../decisions/ADR-046-adopt-ifm-kb-v1.md)
- Adoption date: **2026-08-01**

The file is immutable evidence. Corrections or replacements require a new version,
new digest, and an ADR that identifies the superseded version. Do not silently replace
the DOCX while retaining the same version label.

## Authority order

Implementers apply sources in this order:

1. Approved Ikal business decisions and applicable professionally validated law,
   regulation, contracts, tax, employment, payment, privacy, and retention rules.
2. IKAL Management SPA KB v1.0.
3. Accepted ADRs that specialize or resolve an explicit KB conflict without weakening
   a higher authority.
4. Implemented and tested backend behavior, migrations, and frozen OpenAPI contracts.
5. Supporting backend documentation.
6. UI prompts and visual sources, for visual intent only.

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
