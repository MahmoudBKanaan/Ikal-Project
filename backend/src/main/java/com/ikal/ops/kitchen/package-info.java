/**
 * Minimal SKB MVP kitchen module.
 *
 * <p>The module owns only the physical {@code Kitchen} operating unit, the {@code BrandKitchen}
 * routing link, scoped management operations, and availability support used by order routing.
 * Orders in kitchen lifecycle states remain the MVP operations-board work items.
 *
 * <p>Ticket-specific lifecycles, stations, recipes, production batches, printer integration,
 * inventory consumption, and other production-execution concepts are intentionally deferred until
 * an explicit operational requirement justifies them.
 *
 * @see com.ikal.ops.outlet
 * @see com.ikal.ops.brand
 */
package com.ikal.ops.kitchen;
