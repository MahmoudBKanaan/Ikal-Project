# ADR-016: Customer List readiness and scope

Status: Proposed

The screen inventory marks Customer List READY and the backend implements
`GET /api/v1/customers` with `customer.read` plus export with
`crm.customer.export`. The implemented summary contains only ID, full name,
permission-dependent phone masking, email, status, and creation instant.

The visual requirement additionally asks for brand filtering, last order, total
order count, and complaint flag. Those fields and brand/outlet/kitchen filters are
not in the operation. The service enforces company scope, while the frontend task
requires five-level cache isolation. The frozen OpenAPI baseline and effective
session permission projection also remain blocked.

Implement a page-specific adapter for only the verified summary fields, separate
read/export UI authority, reserve a five-level query key, and register `/customers`
as a private lazy route behind default-false `customerList`. Do not request,
aggregate, display, or infer absent metrics. Activate only after OpenAPI and session
permissions are verified and the scope/filter gap is approved or implemented.
