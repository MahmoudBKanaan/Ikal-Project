# IFM-BE-011 — Customer List projection and scope

Status: BLOCKED — product/scope and OpenAPI verification required

The existing list contract supports query, status, zero-based page, and size, and
returns ID, name, permission-dependent phone, email, status, and creation time.

Before the complete requested screen is activated, approve or implement:

- authoritative brand/outlet/kitchen filtering and scope semantics;
- last-order projection, total order count, and unresolved-complaint indicator;
- explicit email masking behavior alongside `crm.customer.sensitive.read`;
- stable sorting contract and bounded pagination rules;
- audited export filters, masking, range, expiry, and delivery under P0D-019;
- frozen OpenAPI and cross-scope isolation tests.
