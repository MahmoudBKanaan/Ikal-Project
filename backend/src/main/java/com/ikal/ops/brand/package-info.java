/**
 * Brand module (SKB-aligned).
 *
 * <p><strong>Move Brand implementation from {@code organization} to {@code brand}.</strong>
 * All commercial brand identity code lives here—not under {@code com.ikal.ops.organization}.
 *
 * <p>Owns {@code Brand}, brand type/status/positioning, brand services and repositories. Brands
 * must never be hard-coded; they are data. <strong>Ensure a brand can exist without legal entity
 * data</strong>. <strong>Ensure {@code Brand} can link to a legal entity when needed</strong> and
 * <strong>ensure one legal entity can own multiple brands</strong> via non-unique optional {@code
 * brands.legal_entity_id} (SKB §1.3, §18.3).
 *
 * @see com.ikal.ops.organization
 * @see com.ikal.ops.legalentity
 */
package com.ikal.ops.brand;
