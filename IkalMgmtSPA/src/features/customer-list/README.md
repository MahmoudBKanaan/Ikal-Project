# Customer List

The private lazy route is `/customers`. Metadata, breadcrumbs, direct refresh, and
the conditional desktop/mobile People navigation destination are registered.
`customerList` defaults false, so navigation and functional content remain hidden
until the activation contract passes.

Verified backend operations:

- `GET /api/v1/customers` — `customer.read`
- `GET /api/v1/customers/export` — `crm.customer.export`

The page adapter exposes only the implemented summary fields: ID, full name,
backend-returned phone representation, optional email, status, and creation instant.
It does not expose persistence entities or invent brand, last-order, order-count, or
complaint fields. Export visibility is independent from list visibility.

Future queries use
`["customers", "list", companyId, legalEntityId, brandId, outletId, kitchenId,
query, status, page, size]`. The current backend operation enforces company scope;
ADR-016 and IFM-BE-011 block activation until the five-level scope/filter mismatch,
OpenAPI baseline, effective session permissions, and export policy are resolved.

The verified customer projection is presented as responsive cards, giving desktop,
tablet, and mobile equivalent content without hover-only actions. `<bdi>` isolates
masked phones and emails in Arabic RTL and English LTR. The backend UTC creation
instant is rendered with `Intl` in `Asia/Riyadh` while its ISO value remains in the
semantic `<time>` element. The verified list projection has no monetary value, so
currency display is inapplicable; no SAR amount is invented.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
rate-limit, integration-error, offline, disabled, submitting, and success states
are represented. The list is read-only, so form mutation validation and
stale-version submission recovery are not applicable to this contract.

Customer data is memory-only: persistent caching is prohibited and customer
contacts/payloads must not enter URLs, logs, analytics, screenshots, or fixtures.
Caches must clear on logout and scope change. Tests use a synthetic UUID, fictional
name, masked phone, no email, and no production customer data.

Component tests cover adapter validation, rendering, permission separation, all
five scopes, states, Riyadh time, privacy policy, and RTL/LTR. Browser tests cover
desktop/mobile direct URL, refresh, no request, no persistent storage, clean URL,
and hidden pre-activation navigation. Activated happy path, backend 403/404,
session expiry, and backend failure remain blocked until OpenAPI/session activation.

The directory uses the backend's zero-based page/size contract and renders only the
current page. Search and status controls feed server filters; no “load all” or
client aggregation exists. Brand filtering, last order, order count, complaint flag,
and a separately defined activation-status projection remain blocked by IFM-BE-011.

Export is not activated merely because the endpoint exists. The policy requires
`crm.customer.export`, explicit confirmation, visible progress, a server-provided
filename, audit notice, approved P0D-019 delivery rules, and immediate object-URL
revocation after download. Persistent or logged download URLs are forbidden. Until
that policy and handler are implemented, the access predicate fails closed.

No Customer Detail link is rendered because its route and exact access contract are
not yet implemented. `mayLinkCustomerDetail` requires both route availability and
the backend read permission before a row can become navigable.

## Sign-off

| Discipline       | Status  | Required evidence                                              |
| ---------------- | ------- | -------------------------------------------------------------- |
| Product          | Pending | Missing row metrics, brand filter and list behavior approval   |
| Backend          | Pending | IFM-BE-011, frozen OpenAPI and scope-isolation evidence        |
| Security/privacy | Pending | Masking, export, audit, retention and download review          |
| Accessibility    | Pending | Activated filters, cards, pagination and export workflow       |
| QA               | Pending | Staging permissions, large pages, failures and export evidence |
