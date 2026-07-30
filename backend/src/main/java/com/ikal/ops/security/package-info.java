/**
 * security module (SKB-aligned modular monolith package).
 *
 * <p>Authentication, authorization, roles, permissions, and access scopes.
 *
 * <p>Owns: AppUser, RBAC, PermissionService, JWT/OAuth2 resource-server wiring, security admin APIs.
 *
 * <p>Authority: SKB sections 6.4, 9, 16.
 *
 * <p>Standard subpackages: domain, repository, service, api, dto, mapper, event
 * (SKB section 6.5). Optional policy, validation, command, query, integration where needed.
 */
package com.ikal.ops.security;
