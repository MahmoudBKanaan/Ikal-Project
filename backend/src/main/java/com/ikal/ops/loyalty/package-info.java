/**
 * Active loyalty rule, tier, account and append-only points-ledger domain.
 *
 * <p>Rules are explicitly scoped and versioned. Earning, redemption, expiry,
 * refund and manual adjustments are separate idempotent ledger transaction
 * types; balances and tiers are server-derived.
 */
package com.ikal.ops.loyalty;
