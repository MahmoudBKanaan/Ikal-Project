/**
 * Outlet module (SKB-aligned).
 *
 * <p><strong>Implement Outlet under {@code outlet}.</strong> Physical branch / operating location
 * concepts live here—not under {@code com.ikal.ops.organization}.
 *
 * <p>Owns {@code Outlet}, outlet type/status, repositories, and services (SKB §6.3, §18.4).
 * <strong>Ensure an outlet can exist without legal entity data</strong>; brand remains required.
 *
 * @see com.ikal.ops.brand
 * @see com.ikal.ops.legalentity
 * @see com.ikal.ops.kitchen
 */
package com.ikal.ops.outlet;
