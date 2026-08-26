# Loyalty and wallet (IFM-13)

`/marketing/loyalty` is a private lazy feature backed only by the generated
management contract. It replaces the temporary generic CRUD screen.

The feature provides versioned earning, redemption and expiry rules; tier
thresholds and benefits; a privacy-minimized customer selector; derived points
and SAR wallet balances; and append-only ledger views. Manual adjustments require
a signed amount, source type and ID, reason, audit reference, and an accessible
confirmation step. Dangerous mutations do not retry automatically.

Backend authorization remains authoritative:

- `loyalty.account.read` reads customers, rules, tiers and loyalty accounts.
- `loyalty.manage` creates and transitions rules/tiers and runs expiry.
- `loyalty.points.adjust` posts controlled point adjustments.
- `wallet.adjust` reads and adjusts wallet balances.

Query identity includes company, brand, sales-channel, search, customer and
generation values. Scope or selection changes abort in-flight reads. Transport
responses are converted by reviewed adapters before reaching components; wallet
amounts stay decimal strings.

Contract and component evidence lives in the backend
`LoyaltyManagementContractTest` and local `loyalty-settings.test.tsx`.
