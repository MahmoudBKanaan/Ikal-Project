/**
 * Dedicated IFM-43 attendance domain.
 *
 * <p>Owns cross-midnight shift definitions, append-only check-in/out events,
 * attendance projections and reasoned correction decisions. Raw events are
 * immutable; approved corrections affect only the effective projection and
 * retain complete audit history.
 */
package com.ikal.ops.attendance;
