package com.ikal.ops.outlet.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "outlet_hour_exceptions")
public class OutletHourException extends BaseEntity {

    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;

    @Column(name = "exception_date", nullable = false)
    private LocalDate exceptionDate;

    @Column(name = "closed", nullable = false)
    private boolean closed;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    @Column(name = "reason")
    private String reason;

    protected OutletHourException() {}

    public OutletHourException(
            UUID outletId,
            LocalDate exceptionDate,
            boolean closed,
            LocalTime openTime,
            LocalTime closeTime,
            String reason) {
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        replace(exceptionDate, closed, openTime, closeTime, reason);
    }

    public void replace(
            LocalDate exceptionDate,
            boolean closed,
            LocalTime openTime,
            LocalTime closeTime,
            String reason) {
        this.exceptionDate = Objects.requireNonNull(exceptionDate, "exceptionDate is required");
        this.closed = closed;
        this.reason = StringUtils.hasText(reason) ? reason.trim() : null;
        if (closed) {
            this.openTime = null;
            this.closeTime = null;
            return;
        }
        this.openTime = Objects.requireNonNull(openTime, "openTime is required");
        this.closeTime = Objects.requireNonNull(closeTime, "closeTime is required");
    }

    public UUID getOutletId() {
        return outletId;
    }

    public LocalDate getExceptionDate() {
        return exceptionDate;
    }

    public boolean isClosed() {
        return closed;
    }

    public LocalTime getOpenTime() {
        return openTime;
    }

    public LocalTime getCloseTime() {
        return closeTime;
    }

    public String getReason() {
        return reason;
    }
}
