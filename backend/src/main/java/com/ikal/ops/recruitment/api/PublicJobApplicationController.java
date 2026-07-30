package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import com.ikal.ops.recruitment.service.PublicJobApplicationSubmissionService;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous job-application submission endpoint defined by SKB v3 section 31.5. */
@RestController
@RequestMapping("/api/v1/public/job-applications")
public class PublicJobApplicationController {
    private final PublicJobApplicationSubmissionService submissions;

    public PublicJobApplicationController(PublicJobApplicationSubmissionService submissions) {
        this.submissions = Objects.requireNonNull(submissions, "submissions is required");
    }

    @PostMapping
    public ApiResponse<PublicJobApplicationSubmissionResponse> submit(
            @Valid @RequestBody PublicJobApplicationRequest request) {
        return ApiResponse.success(submissions.submit(request, clientIp()));
    }

    private static String clientIp() {
        return RequestContextHolder.get()
                .map(context -> context.ipAddress())
                .filter(Objects::nonNull)
                .orElse("unknown");
    }
}
