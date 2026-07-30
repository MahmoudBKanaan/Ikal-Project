# Customer Detail

The private lazy route is `/customers/:customerId`, with localized metadata,
breadcrumbs, strict UUID matching, and direct-refresh behavior. It is contextual,
not a primary navigation destination. `customerDetail` defaults false.

Verified backend support is limited to customer search summaries and
`GET /api/v1/customers/{id}/addresses`. Base reads use `customer.read`; the backend
uses `crm.customer.sensitive.read` to decide whether address details are masked.
No complete profile/history operation or status-action permission contract exists.

The frontend therefore defines contract status and access models only—no persistence
entities, profile aggregation, status buttons, fake fields, or success projection.
Each future read uses
`["customers", "detail", customerId, companyId, legalEntityId, brandId, outletId,
kitchenId]`, allowing shared scope transitions to cancel and clear incompatible data.

The bilingual contract-state layout reflows on desktop, tablet, and mobile, uses no
hover-only behavior, and renders no sensitive identifier or customer data.

Arabic RTL and English LTR metadata and labels are implemented. The opaque UUID is
required by the approved route but is never rendered; future mixed-direction contact
values must use bidi isolation. No approved detail instant or monetary field exists,
so Asia/Riyadh time and backend currency presentation are currently inapplicable and
no sample value is invented.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
rate-limit, safe not-found, integration-error, offline, disabled, and submitting
contract states exist. A success state, functional validation, and stale-version
mutation recovery remain blocked because no complete projection or mutation contract
exists.

Customer Detail is memory-only. Apart from the required opaque path ID, customer
data must not enter URLs, persistent storage, logs, analytics, screenshots, fixtures,
or stale caches. Query data must clear on logout and scope change. Tests use one
synthetic UUID and scope labels only.

## Contract and acceptance evidence

- **API:** verified address read is `GET /api/v1/customers/{id}/addresses`;
  complete profile/history/status operations are tracked by IFM-BE-012.
- **Query key:** customer ID plus company, legal entity, brand, outlet, and kitchen.
- **Permissions:** `customer.read`, `crm.customer.sensitive.read`; status action
  permission remains undefined.
- **Feature flag:** `customerDetail`, default false.
- **Tests:** component coverage includes permissions, five scopes, every safe state,
  privacy and RTL/LTR. Browser coverage includes desktop/mobile direct URL, refresh,
  no API request, and no browser storage.

Activated happy path, server denial, session expiry, safe 404, and backend failure
E2E tests remain blocked until the OpenAPI/session/detail contracts are implemented.

IFM-BE-012 defines a dedicated privacy-minimal management projection plus separate
contact, consent, address, order, complaint, rating/comment, account-status, and
risk/blacklist subresources. Each section requires its own backend-approved
permission. Permission names that do not yet exist remain `null` and fail closed.

Future sections must be separate lazy-loaded tabs. `mayLoadCustomerDetailSection`
allows a request only for the currently selected tab and only when its explicit
effective permission exists. This prevents eager fetching of unopened sensitive
sections.

Lifecycle actions remain absent. Their gate requires an explicit backend permission,
confirmation, a non-blank reason, and acknowledgement that the action is audited.
IFM-BE-012 additionally requires idempotency, conflict handling, and an audit receipt.

Both backend 403 and 404 resource responses map to the same safe not-found state so
the UI does not reveal whether an inaccessible customer exists. Other failures use
the generic safe integration state.

The route remains default-disabled and has no functional profile or navigation entry.

## Required sign-off

| Discipline       | Status  | Required evidence                                                 |
| ---------------- | ------- | ----------------------------------------------------------------- |
| Product          | Pending | Profile sections, lifecycle and risk/blacklist behavior approval  |
| Backend          | Pending | IFM-BE-012 operations, permissions, OpenAPI and isolation tests   |
| Security/privacy | Pending | Masking, tab access, concealment, audit and retention review      |
| Accessibility    | Pending | Activated tabs, dialogs, histories and responsive workflow review |
| QA               | Pending | Staging permissions, lifecycle, 403/404 and failure evidence      |

Only accountable human reviewers may approve these gates.
