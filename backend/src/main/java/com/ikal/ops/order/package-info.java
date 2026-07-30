/**
 * order module (SKB-aligned modular monolith package).
 *
 * <p>Customer and management order lifecycle (MVP).
 *
 * <p>Owns: Order, OrderItem, status history, and server-side totals when implemented.
 *
 * <p>Authority: SKB sections 6.4, 20.
 *
 * <p>Standard subpackages: domain, repository, service, api, dto, mapper, event
 * (SKB section 6.5). Optional policy, validation, command, query, integration where needed.
 */
package com.ikal.ops.order;
