package com.ikal.ops.rating.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.rating.dto.*;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface RatingModerationService {
    PageResponse<RatingSummary> search(RatingSearchQuery query, CurrentUser user);
    RatingDetail get(UUID id, CurrentUser user);
    RatingDetail publish(UUID id, String key, CurrentUser user);
    RatingDetail hide(UUID id, RatingModerationRequest request, String key, CurrentUser user);
    RatingDetail reject(UUID id, RatingModerationRequest request, String key, CurrentUser user);
    RatingReportResponse report(UUID id, RatingReportRequest request, String key, CurrentUser user);
}
