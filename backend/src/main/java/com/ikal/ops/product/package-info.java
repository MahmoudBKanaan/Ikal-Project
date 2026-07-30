/**
 * product module (SKB-aligned modular monolith package).
 *
 * <p>Internal product and SKU identity (MVP).
 *
 * <p>Owns: ProductCategory, Product, and ProductVariant (implemented), plus related services.
 *
 * <p>Authority: SKB sections 6.4, 19.1-19.3.
 *
 * <p>Standard subpackages: domain, repository, service, api, dto, mapper, event
 * (SKB section 6.5). Optional policy, validation, command, query, integration where needed.
 */
package com.ikal.ops.product;
