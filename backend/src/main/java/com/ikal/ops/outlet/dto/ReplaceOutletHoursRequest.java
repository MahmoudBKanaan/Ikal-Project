package com.ikal.ops.outlet.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ReplaceOutletHoursRequest(
        @NotNull @Valid List<WeeklyHourRequest> weekly,
        @Valid List<DatedExceptionRequest> exceptions
) {
    public record WeeklyHourRequest(
            @NotNull DayOfWeek dayOfWeek, boolean closed, LocalTime openTime, LocalTime closeTime) {}

    public record DatedExceptionRequest(
            @NotNull LocalDate exceptionDate,
            boolean closed,
            LocalTime openTime,
            LocalTime closeTime,
            String reason) {}
}
