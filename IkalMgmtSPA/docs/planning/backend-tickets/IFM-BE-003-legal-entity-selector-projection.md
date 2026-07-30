# IFM-BE-003 — Legal Entity Selector Linked Brands Projection

Status: OPEN  
Priority: P1  
Frontend flag: `legalEntitySelector` (default `false`)  
Related: SCR-06-020, ADR-008, P0D-009

## Outcome

Define an authoritative selector projection for legal entities available to the
authenticated user in the selected company context. It must include bilingual legal
name, city, status, current-scope eligibility, and optional linked-brand summaries.
It must also provide an explicit authorization signal for company-wide/no-legal-entity
context; absence must fail closed.

`LegalEntityResponse.brandId` is documented as an optional legacy reverse link and
cannot represent the required one-to-many linked-brand list. The browser must not query
unrestricted brand lists and assemble this relationship.

## Acceptance evidence

- approved company/legal-entity/brand hierarchy and frozen OpenAPI;
- `legal_entity.read` company/brand scope-isolation tests;
- zero, one, and multiple linked-brand cases with bilingual names;
- current selection, inactive entity, revoked access and safe 403/404 tests;
- privacy review proving registration, VAT, and national-address data are excluded.
