# Customer list (IFM-14)

`/customers` uses the generated `searchCustomers` operation and a reviewed
transport adapter. Rows are always privacy-minimal: full name, masked phone,
masked email, lifecycle status and registration time. The list never returns an
unmasked contact projection, even when the actor has sensitive-detail access.

Search is server-paginated. Status, Unicode search, allowlisted sort field,
direction, page and size are included in a typed query key together with locale
and every active scope identifier. A scope or permission change changes the
resource key, aborts the old request and prevents stale rows from rendering.
The backend also binds every query to the authenticated Ikal company and adds an
ID tie-breaker to every allowed sort.

Customer exports use the shared bounded workflow:

1. `POST /api/v1/customers/exports` creates an idempotent filtered job.
2. `GET /api/v1/customers/exports/{id}` provides status and expiry metadata.
3. `POST /api/v1/customers/exports/{id}/download` audits access and returns a
   short-lived signed URL.

Unfiltered and over-10,000-row requests fail closed. Generated CSV artifacts use
masked contacts, private opaque storage keys, one-hour retention, formula-injection
escaping, `customer.export`, an accessible confirmation and visible progress.
