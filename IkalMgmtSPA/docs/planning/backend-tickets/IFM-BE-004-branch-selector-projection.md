# IFM-BE-004 — Branch Selector Display Projection

Status: OPEN  
Priority: P1  
Frontend flag: `branchSelector` (default `false`)  
Related: SCR-07-020, ADR-009, P0D-009

## Outcome

Supply server-authorized Branch Selector display metadata without exposing unrestricted
lists. Each outlet needs a bilingual brand summary or explicit unavailable value, plus
linked-kitchen indicators filtered by `kitchen.read`.

The browser may group independently authorized kitchen results by outlet, but must not
resolve raw `brandId` values through an unrestricted brand catalogue or reveal kitchen
existence to users lacking `kitchen.read`.

Backend service code has `listBrandKitchens`, but `KitchenController` exposes no GET
operation for brand-kitchen assignments. OpenAPI must add an authorized read operation
or include equivalent assignment indicators in the selector projection.

## Acceptance evidence

- approved hierarchy and frozen OpenAPI;
- outlet-only, kitchen-only, both-permission and neither-permission tests;
- cross-brand/outlet isolation and revoked-access tests;
- bilingual brand label and zero/multiple kitchen indicator fixtures;
- privacy tests proving addresses, coordinates, and capacity are excluded.
