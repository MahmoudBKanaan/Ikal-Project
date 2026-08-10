# BKG-006 — Price History and Optimistic Conflict Contract

Status: IMPLEMENTED — VALIDATION BLOCKED  
Priority: P1  
Owner role: Backend technical lead; person: UNASSIGNED  
Reviewer role: IFM technical lead; person: UNASSIGNED

Implemented list/history, detail, effective-date resolution, update and deactivate
operations alongside create. Responses expose price as an exact decimal string and a
stable optimistic version. Update/deactivate require the version. Stale versions and
overlapping active validity ranges produce the shared 409 conflict envelope.

Evidence: `MenuItemPricingController`, `DefaultMenuItemPricingService`,
`MenuItemPriceResponse`, price request DTOs, `GlobalExceptionHandler`, ADR-041.

Closure awaits frozen OpenAPI, tests prohibited for this task and named review.
