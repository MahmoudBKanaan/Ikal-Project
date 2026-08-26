package com.ikal.ops.rating.dto;

import java.util.List;

public record RatingDetail(RatingSummary rating, List<RatingReportResponse> reports,
        List<RatingHistoryResponse> moderationHistory) {}
