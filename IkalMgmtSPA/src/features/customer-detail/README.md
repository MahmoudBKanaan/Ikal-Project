# Customer Detail

The private lazy route is `/customers/:customerId` (IFM-15). Direct refresh uses a
strict UUID. Navigation from the customer list is contextual.

The page is divided into separately permissioned sections. Only the selected
authorized section is requested:

| Section    | Permission gate                                                                |
| ---------- | ------------------------------------------------------------------------------ |
| Profile    | `customer.read`; unmasked contact requires `customer.sensitive.read` (audited) |
| Addresses  | `customer.read`                                                                |
| Orders     | `customer.read` or `orders.order.read`                                         |
| Complaints | `complaint.read` or `customer.read`                                            |
| Ratings    | `rating.moderate` or `customer.read`                                           |
| Loyalty    | `loyalty.read` / `loyalty.account.read` / `loyalty.manage`                     |
| Wallet     | `loyalty.read` / `loyalty.account.read` / `wallet.adjust`                      |
| Privacy    | `customer.privacy.manage`                                                      |

Unauthorized sections are omitted from the tablist and are not fetched. Query keys
include company, legal entity, brand, outlet, and kitchen so scope changes cancel
and clear incompatible cache. 403 and 404 map to the same safe not-found state.

Privacy requests support list, detail, and resolve. Resolve accepts only
`COMPLETED` or `REJECTED`, a non-blank reason, and an explicit audit
acknowledgement. The backend records an audit event without storing request notes
or contact values.

Loyalty and wallet adjustments reuse `LoyaltyWalletAdjustmentForm`. Points
adjustment requires `loyalty.manage` or `loyalty.points.adjust`. Wallet
adjustment requires `wallet.adjust`.

Related records navigate to `/orders/:orderId` and `/complaints`. The opaque
customer UUID is never rendered.
