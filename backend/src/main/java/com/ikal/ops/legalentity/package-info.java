/**
 * Legal entity module (SKB-aligned).
 *
 * <p><strong>Move LegalEntity implementation from {@code organization} to
 * {@code legalentity}.</strong> All legal/tax identity code lives here—not under
 * {@code com.ikal.ops.organization}.
 *
 * <p>Owns {@code LegalEntity}, certificates, CR/VAT fields, repositories, and services. Legal
 * entity is not equal to brand. <strong>Ensure {@code legal_entities} has no mandatory brand
 * relationship</strong> and <strong>ensure one legal entity can own multiple brands</strong> via
 * many {@code brands.legal_entity_id} links; LE may also exist with no brand (SKB §1.3, §18.2).
 *
 * @see com.ikal.ops.organization
 * @see com.ikal.ops.brand
 */
package com.ikal.ops.legalentity;
