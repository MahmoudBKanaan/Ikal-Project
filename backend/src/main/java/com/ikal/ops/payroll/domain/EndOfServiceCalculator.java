package com.ikal.ops.payroll.domain;

import java.math.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** Deterministic IFM simulation; production use remains subject to Saudi legal review. */
public final class EndOfServiceCalculator {
    private EndOfServiceCalculator() {}
    public record Result(long serviceDays, BigDecimal amount) {}
    public static Result simulate(LocalDate serviceStart, LocalDate serviceEnd, BigDecimal baseSalary) {
        Objects.requireNonNull(serviceStart);
        Objects.requireNonNull(serviceEnd);
        if (serviceEnd.isBefore(serviceStart)) throw new IllegalArgumentException("serviceEnd cannot precede serviceStart");
        if (baseSalary == null || baseSalary.signum() < 0 || baseSalary.scale() > 4) {
            throw new IllegalArgumentException("baseSalary is invalid");
        }
        long days = ChronoUnit.DAYS.between(serviceStart, serviceEnd);
        BigDecimal years = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(365), 8, RoundingMode.HALF_UP);
        BigDecimal firstFiveYears = years.min(BigDecimal.valueOf(5)).multiply(new BigDecimal("0.5"));
        BigDecimal laterYears = years.subtract(BigDecimal.valueOf(5)).max(BigDecimal.ZERO);
        return new Result(days, baseSalary.multiply(firstFiveYears.add(laterYears))
                .setScale(4, RoundingMode.HALF_UP));
    }
}
