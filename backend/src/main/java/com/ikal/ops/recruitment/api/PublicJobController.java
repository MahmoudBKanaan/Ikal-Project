package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.service.PublicJobQueryService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous recruitment endpoints defined by SKB v3 section 31.5. */
@RestController
@RequestMapping("/api/v1/public/jobs")
public class PublicJobController {
    private final PublicJobQueryService jobs;

    public PublicJobController(PublicJobQueryService jobs) {
        this.jobs = Objects.requireNonNull(jobs, "jobs is required");
    }

    @GetMapping
    public ApiResponse<List<PublicJobResponse>> list(
            @RequestParam(required = false) String query) {
        return ApiResponse.success(query == null
                ? jobs.listPublished(locale())
                : jobs.searchPublished(query, locale()));
    }

    @GetMapping("/{id}")
    public ApiResponse<PublicJobResponse> get(@PathVariable UUID id) {
        return ApiResponse.success(jobs.getPublished(id, locale()));
    }

    private static String locale() {
        return RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
    }
}
