# ADR-017: Customer Detail contract gap

Status: Proposed

The backend exposes company-scoped customer search and
`GET /api/v1/customers/{id}/addresses`, guarded by `customer.read`, with conditional
address masking through `crm.customer.sensitive.read`. It does not expose the
complete profile, consent, order, complaint, rating/comment, risk, blacklist, or
account-status mutation contracts required by Customer Detail.

Register the dynamic route behind default-false `customerDetail`, reserve a
customer-and-five-scope query key, and expose only contract-unavailable states. Do
not assemble a profile by scanning customer pages or inventing status permissions.
Activation requires IFM-BE-012, frozen OpenAPI, effective permissions, and approved
scope/privacy semantics.
