package com.ikal.ops.common.api;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Operator-facing pagination limits (SKB §9.5).
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 *
 * <p>Bound from {@code ikal.api.pagination.*}. Defaults match {@link PageSizeEnforcer} /
 * {@link PaginationRequest} constants. Runtime enforcement for {@link PaginationRequest} uses
 * {@link PageSizeEnforcer#DEFAULT_MAX_PAGE_SIZE} unless callers inject {@link #enforcer()}.
 *
 * <p>Example:
 *
 * <pre>
 * ikal:
 *   api:
 *     pagination:
 *       max-page-size: 100
 *       default-page-size: 20
 * </pre>
 */
@ConfigurationProperties(prefix = "ikal.api.pagination")
public class PaginationProperties {

    /**
     * Maximum allowed page size / limit. Requests above this are rejected.
     */
    private int maxPageSize = PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE;

    /**
     * Default page size when the client omits {@code size}.
     */
    private int defaultPageSize = PaginationRequest.DEFAULT_PAGE_SIZE;

    public int getMaxPageSize() {
        return maxPageSize;
    }

    public void setMaxPageSize(int maxPageSize) {
        this.maxPageSize = maxPageSize;
    }

    public int getDefaultPageSize() {
        return defaultPageSize;
    }

    public void setDefaultPageSize(int defaultPageSize) {
        this.defaultPageSize = defaultPageSize;
    }

    /**
     * Builds a {@link PageSizeEnforcer} from the configured maximum after validating properties.
     */
    public PageSizeEnforcer enforcer() {
        if (maxPageSize < PageSizeEnforcer.MIN_PAGE_SIZE) {
            throw new IllegalStateException(
                    "ikal.api.pagination.max-page-size must be >= " + PageSizeEnforcer.MIN_PAGE_SIZE);
        }
        if (defaultPageSize < PageSizeEnforcer.MIN_PAGE_SIZE) {
            throw new IllegalStateException(
                    "ikal.api.pagination.default-page-size must be >= " + PageSizeEnforcer.MIN_PAGE_SIZE);
        }
        if (defaultPageSize > maxPageSize) {
            throw new IllegalStateException(
                    "ikal.api.pagination.default-page-size must not exceed max-page-size");
        }
        return new PageSizeEnforcer(maxPageSize);
    }
}
