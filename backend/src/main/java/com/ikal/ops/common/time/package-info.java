/**
 * Shared timezone constants and helpers (SKB §18.1).
 *
 * <p><strong>Add timezone constants for Asia/Riyadh.</strong>
 *
 * <p>Owns {@link com.ikal.ops.common.time.IkalTimeZones}: default business zone {@code
 * Asia/Riyadh}, UTC for technical storage, resolve/require helpers, and Riyadh clock/date helpers.
 *
 * <p>Persist technical timestamps as UTC {@link java.time.Instant} / {@code timestamptz}; use
 * Riyadh for company defaults and business-local presentation.
 */
package com.ikal.ops.common.time;
