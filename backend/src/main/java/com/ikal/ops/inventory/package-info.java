/**
 * Active inventory module owning items, storage locations, lots, stock counts, and the
 * append-only stock movement ledger. Inventory balances are projections derived solely from
 * signed movement quantities; no API or persistence entity permits direct balance editing.
 */
package com.ikal.ops.inventory;
