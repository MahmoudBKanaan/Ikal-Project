/**
 * audit module (SKB-aligned modular monolith package).
 *
 * <p>Audit events and security events.
 *
 * <p>Owns: Append-oriented AuditEvent and SecurityEvent recording and authorized query APIs.
 *
 * <p>Authority: SKB sections 6.4, 9.8, 17.
 *
 * <p>Standard subpackages: domain, repository, service, api, dto, mapper, event
 * (SKB section 6.5). Optional policy, validation, command, query, integration where needed.
 */
package com.ikal.ops.audit;
