package com.ikal.ops.outlet.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "outlet_operating_hours")
public class OutletOperatingHour extends BaseEntity {

    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 16)
    private DayOfWeek dayOfWeek;

    @Column(name = "closed", nullable = false)
    private boolean closed;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    protected OutletOperatingHour() {}

    public OutletOperatingHour(
            UUID outletId, DayOfWeek dayOfWeek, boolean closed, LocalTime openTime, LocalTime closeTime) {
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        replace(dayOfWeek, closed, openTime, closeTime);
    }

    public void replace(DayOfWeek dayOfWeek, boolean closed, LocalTime openTime, LocalTime closeTime) {
        this.dayOfWeek = Objects.requireNonNull(dayOfWeek, "dayOfWeek is required");
        this.closed = closed;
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

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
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
}
