# IKAL implementation authority

## Adopted authority

**IKAL Unified Canonical Knowledge Base v3.1** is the sole implementation authority
for this repository and workstream. Both v3.1 addenda are normative.

| Field | Value |
| --- | --- |
| Document | IKAL Unified Canonical Knowledge Base |
| Version | **3.1** |
| Document date | 15 August 2026 |
| Adoption date | 2026-08-19 |
| Status | Active implementation authority |
| Canonical file | `/Knowledge Base.txt` |
| SHA-256 | `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c` |
| Size (bytes) | 193182 |
| IFM adoption ADR | [ADR-049](../../IkalMgmtSPA/docs/decisions/ADR-049-adopt-kb-v3-1.md) |

The file is immutable evidence. A later version requires a new digest and an ADR that
names this version as superseded. Do not replace `Knowledge Base.txt` while keeping
the v3.1 label.

## v3.1 addenda (normative)

1. **Backend-managed brand home hero carousels** — extends KB sections 29, 37
   (IFM-21), 39 (MOB-08), 49, and 61. Brand home heroes are a 1–10 image carousel at
   4970:2297 ±1%, PNG/JPEG/WebP, maximum 10 MB, after the private upload and malware
   scan lifecycle. IFM `/content` is the management surface. Luqma Home consumes
   `GET /api/v1/public/brands/{brandCode}/hero-images` and must not keep a runtime
   hero-image array.
2. **Canonical Saudi city and neighborhood catalogue** — extends KB sections 29
   (CustomerAddress), 30.1, 39, 49, and 61.7. New and updated customer addresses
   require `cityId` and `neighborhoodId`. Delivery matching still requires coordinates
   and an active service area; a catalogue pair is never sufficient by itself.

Where v3.0 body text is less specific, these addenda govern.

## Authority order

1. Approved Ikal business decisions and applicable professionally validated law,
   regulation, contracts, tax, employment, payment, privacy, and retention rules.
2. Knowledge Base **v3.1**, including both addenda.
3. Accepted ADRs that specialize or resolve an explicit KB conflict without weakening
   a higher authority.
4. Implemented and tested backend behavior, migrations, and the current OpenAPI
   contract.
5. Supporting product documentation.
6. UI prompts and visual sources, for visual intent only.

When OpenAPI or code differs from v3.1, record and resolve the discrepancy. No
contributor may silently alter money, permissions, privacy, or business state.

## Local-dev scope rule (D-002, D-004)

Local development is the first operational target. Every capability documented in
v3.1 is in implementation scope for the local-dev profile, including capabilities
that older IFM documents labelled post-MVP, quarantined, or out of MVP.

A missing provider, endpoint, permission, migration, seed relationship, or client
integration is an **implementation defect**, not an accepted scope exclusion.
Production-only hardening (cloud deployment, issuer-enforced MFA) remains outside
this baseline, as Part XIV of the knowledge base records.

## Historical sources (not implementation authority)

These remain source evidence. They do not define current implementation scope.

| Source | Last recorded identity | Disposition |
| --- | --- | --- |
| IKAL Management SPA Knowledge Base v1.0 | SHA-256 `7058e074837b7c59161abd6896a981bedf70e1010ca12dcb77f9ea4efda79d11` (ADR-046); binary is no longer in the tree | Historical IFM scope. Superseded by this record and ADR-049. |
| Server Knowledge Base v3 | `backend/Server knowledge base V3.txt` | Historical backend source. Unified KB v3.1 governs when they conflict. |
| Ikal Foods Public SPA Knowledge Base v1.0 | cited by Public SPA controlled records | Historical public-SPA source. Unified KB v3.1 governs when they conflict. |
| Project Knowledge Base V2.1 | cited inside KB v3.1 source basis | Historical. |
| `Knowledge Base.docx` | SHA-256 `faafc8dba989870c75c43bff7bbba76971ef16e74c964d14bc104fbe0c9e4a81` (older than the v3.1 text; 2026-08-10) | Non-authoritative export. Use `Knowledge Base.txt`. |

The IFM inventory of marked historical scope documents is
[HISTORICAL_IFM_SCOPE.md](../../IkalMgmtSPA/docs/governance/HISTORICAL_IFM_SCOPE.md).

## Verify the digest

From the repository root, in PowerShell:

```powershell
Get-FileHash -Algorithm SHA256 -Path '.\Knowledge Base.txt'
```

The SHA-256 must match `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`.
A mismatch means the file changed and this record must be revised through a new ADR.
