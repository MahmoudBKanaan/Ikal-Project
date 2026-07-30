/**
 * common module (SKB-aligned modular monolith package).
 *
 * <p>Shared foundation infrastructure used by all modules.
 *
 * <p>Owns: API envelope (pagination, max page-size, sorting allowlist), money value validation and
 * SAR-first currency utilities, Asia/Riyadh timezone constants, base/scoped entities, request
 * context, i18n, exceptions, shared validation, Arabic search normalization.
 *
 * <p>Authority: SKB sections 6.3, 6.4, 14, 15.
 *
 * <p>Standard subpackages: domain, repository, service, api, dto, mapper, event
 * (SKB section 6.5). Optional policy, validation, command, query, integration where needed.
 */
package com.ikal.ops.common;
