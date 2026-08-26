/**
 * Outlet-owned kitchen and order-line routing module.
 *
 * <p>Every physical {@code Kitchen} belongs to one outlet and exposes an outlet-local routing key.
 * Brand menu items retain that stable key, while every order item snapshots the physical kitchen
 * resolved inside the selected outlet. There is no direct brand-to-kitchen relationship.
 *
 * <p>Sending an order to kitchens emits one transition event per distinct routed kitchen. Printer
 * and kitchen-display adapters consume that boundary and select only lines carrying their kitchen
 * identifier. Stations remain optional sub-locations inside a kitchen.
 *
 * @see com.ikal.ops.outlet
 * @see com.ikal.ops.brand
 */
package com.ikal.ops.kitchen;
