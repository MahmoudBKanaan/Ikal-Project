/**
 * Global exception mapping to the standard API envelope (SKB §15.4).
 *
 * <p><strong>Update {@code GlobalExceptionHandler} to handle all SKB v3 exception types.</strong>
 *
 * <p><strong>Ensure production never returns stack traces.</strong>
 *
 * <p><strong>Ensure production never returns SQL errors.</strong>
 *
 * <p><strong>Ensure production never returns token contents.</strong>
 *
 * <p><strong>Ensure production never returns internal secret references.</strong>
 *
 * <p>SKB §15.4 coverage: validation, access denied, authentication failure, not found
 * (not-found-or-access-denied), business rule, integration, upload, rate limit, unexpected; plus
 * dedicated data-access / SQL / persistence mapping to catalog {@code internal.error}; JWT /
 * authentication failures map to catalog auth messages without token values; internal secret
 * references (ARNs, passwords, API keys, PEM material) never appear in client envelopes.
 *
 * <p>Owns {@link com.ikal.ops.common.exception.GlobalExceptionHandler} and the domain exception /
 * localizer types used by it.
 */
package com.ikal.ops.common.exception;
