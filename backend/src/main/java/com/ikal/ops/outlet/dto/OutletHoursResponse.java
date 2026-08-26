package com.ikal.ops.outlet.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record OutletHoursResponse(
        UUID outletId,
        List<WeeklyHour> weekly,
        List<DatedException> exceptions
) {
    public record WeeklyHour(
            DayOfWeek dayOfWeek, boolean closed, LocalTime openTime, LocalTime closeTime, Long version) {}

    public record DatedException(
            LocalDate exceptionDate,
            boolean closed,
            LocalTime openTime,
            LocalTime closeTime,
            String reason,
            Long version) {}
}
