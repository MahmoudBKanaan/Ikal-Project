# IFM-BE-002 — Brand Selector Access Projection

Status: OPEN  
Priority: P1  
Frontend flag: `brandSelector` (default `false`)  
Related: SCR-05-020–SCR-05-024, ADR-007, P0D-009

## Outcome

Provide a Brand Selector projection filtered to the selected company and the user’s
effective `brand.read` scopes. The browser must not infer authorization from the
general brand catalogue.

## Required contract decisions

- authoritative outlet count or an explicit unavailable value;
- effective company-wide versus brand-only scope for every option;
- an explicit signal authorizing “All Brands”;
- active/selectable state and behavior when access is revoked;
- stable scope version or equivalent stale-access detection;
- safe 403/404 behavior that does not reveal inaccessible brands.

The response must never use a concealed count as zero. The frontend stores only the
selected opaque brand ID and revalidates it against the current projection before use.

## Acceptance evidence

- approved P0D-009 hierarchy and frozen OpenAPI;
- company-wide, brand-only, inactive, cross-company and revoked-access tests;
- two-brand cache/scope-isolation tests;
- Arabic/English fixtures without sensitive operational data;
- frontend adapter, permission, scope-transition and staging E2E evidence.
