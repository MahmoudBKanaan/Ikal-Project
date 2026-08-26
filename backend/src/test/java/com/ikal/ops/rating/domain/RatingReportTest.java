package com.ikal.ops.rating.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RatingReportTest {
    @Test
    void createsOpenReportAndRecordsModeratorReview() {
        RatingReport report = new RatingReport(UUID.randomUUID(), UUID.randomUUID(), "Abusive wording");
        UUID moderator = UUID.randomUUID();
        Instant reviewedAt = Instant.parse("2026-08-20T10:00:00Z");

        assertThat(report.getStatus()).isEqualTo(RatingReportStatus.OPEN);
        report.review(moderator, reviewedAt);

        assertThat(report.getStatus()).isEqualTo(RatingReportStatus.REVIEWED);
        assertThat(report.getReviewedBy()).isEqualTo(moderator);
        assertThat(report.getReviewedAt()).isEqualTo(reviewedAt);
    }

    @Test
    void rejectsBlankOrDangerousReasons() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                new RatingReport(UUID.randomUUID(), UUID.randomUUID(), " "));
        assertThatIllegalArgumentException().isThrownBy(() ->
                new RatingReport(UUID.randomUUID(), UUID.randomUUID(), "<script>alert(1)</script>"));
    }
}
