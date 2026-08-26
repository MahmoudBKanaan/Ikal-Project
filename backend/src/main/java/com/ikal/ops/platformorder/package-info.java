/**
 * Platform-order ingestion and restricted operations. Every provider event is retained by
 * provider event identity. External-order duplicates and out-of-order sequences remain visible
 * but cannot create orders; valid failures may be explicitly reprocessed with idempotency.
 */
package com.ikal.ops.platformorder;
