# BKG-004 — Menu Category Management Contracts

Status: IMPLEMENTED — VALIDATION BLOCKED  
Priority: P1  
Accountable owner role: Backend technical lead  
Accountable person: UNASSIGNED  
Reviewer role: IFM technical lead  
Reviewer: UNASSIGNED

`/api/v1/menu/categories` now provides list/search, detail, create, update, reorder,
activate and deactivate contracts with `menu.read`/`menu.manage`, backend company/brand
scope enforcement, optimistic versions, mutation audit, parent membership validation
and concealed resource failures.

Evidence: backend menu category controller/service/DTOs, IFM-BE-005 and ADR-040.

Closure awaits the tests prohibited for this task, frozen OpenAPI, named
owner/reviewer and approval.
