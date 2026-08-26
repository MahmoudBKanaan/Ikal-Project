/**
 * Active payroll module.
 *
 * <p>Owns effective-dated salary profiles, payroll runs and calculated lines, advance
 * approvals, and end-of-service calculations. Mutations use exact decimal money,
 * persistent idempotency receipts, scoped authorization, and business audit events.
 *
 * <p>Preparation and calculation are maker operations. Approval is performed by a different
 * checker, and only that checker can post the approved run. Posting creates an immutable,
 * balanced accounting source journal; corrections are made through reversing entries rather
 * than by editing the posted payroll source.
 *
 * <p>The EOS operation is an operational simulator. Its response explicitly indicates that
 * production use requires legal review; it is not a compliance opinion.
 */
package com.ikal.ops.payroll;
