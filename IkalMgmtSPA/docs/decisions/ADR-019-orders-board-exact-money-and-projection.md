# ADR-019: Orders Board exact money and projection

Status: Proposed

The backend implements order search/detail and transition operations with exact
permissions and scope enforcement. However, Jackson currently serializes the
`BigDecimal grandTotal` as a JSON number, while IFM API-013 requires exact decimal
strings. The summary also lacks display order number, payment status, localized
brand/outlet labels, and urgent exception flags requested by the board.

Implement an immutable frontend view model and separate transition permission plan,
but reject numeric totals at the adapter boundary. Keep `/orders` behind
default-false `ordersBoard` until IFM-BE-014, P0D-014, frozen OpenAPI, and effective
session scope/permissions are approved. Never calculate totals, elapsed operational
alerts, or valid transitions in the browser.
