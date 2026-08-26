# IFM-23 Inventory

Canonical route: `/inventory`.

This feature consumes the dedicated inventory item, storage location, lot, balance,
movement, transfer, adjustment, and stock-count contracts. Balances are read-only
projections derived from the append-only movement ledger. All dangerous operations
use idempotency keys, disable retries, require server authorization, and show an
explicit consequence confirmation.

Reads require `inventory.read`; mutations require `inventory.manage`. Query identity
contains every selected scope dimension and locale. Changing scope aborts the active
workspace read before the new scope is loaded.
