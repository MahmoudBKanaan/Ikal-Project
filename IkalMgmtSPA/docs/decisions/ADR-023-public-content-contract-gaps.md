# ADR-023: Public Content contract gaps

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-21-001–SCR-21-005
- Backend dependency: IFM-BE-018

The backend implements page list/create/update/publish and create/update operations for
blocks, banners, FAQs, and legal documents. It does not expose complete list/detail,
reorder, protected preview, unpublish, publication-role/version-note, or cache
invalidation contracts required by the KB. The frontend also lacks a frozen OpenAPI
snapshot and P0D-010 is unresolved.

Register `/content` and strict models, but keep `publicContentEditor` false and omit
navigation, reads, editors, and mutations until P0D-010, IFM-BE-018, and this ADR are
approved. Backend permissions and `403`/safe `404` remain authoritative.
