# Offers and coupons

IFM-12 is a dedicated lazy feature with canonical list, create, and detail/editor
routes under `/marketing/offers`. It uses only generated operations backed by
`promotion.read` and `promotion.manage`.

The backend owns eligibility and all financial calculations. The SPA submits
decimal strings, campaign conditions, effect rules, audience and channel context
to the protected simulation operation. Publication requires a reviewed explicit
confirmation and optimistic version; mutation retries are disabled.

Campaign detail includes coupon creation, bounded batch creation, deactivation,
usage limits, and redemption search. Query identity includes every active scope
dimension and the campaign ID, and the shared resource loader cancels reads on
route or scope changes.
