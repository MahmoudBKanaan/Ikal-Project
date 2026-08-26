package com.ikal.ops.analytics.dto;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReportDtosTest {
    @Test
    void rejectsReversedAndUnboundedDateRanges() {
        assertThatThrownBy(() -> new ReportDtos.ReportRunRequest(
                LocalDate.parse("2026-08-02"), LocalDate.parse("2026-08-01"),
                null, null, null, null, 50)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReportDtos.ReportRunRequest(
                LocalDate.parse("2025-01-01"), LocalDate.parse("2026-08-01"),
                null, null, null, null, 50)).isInstanceOf(IllegalArgumentException.class);
    }
}
