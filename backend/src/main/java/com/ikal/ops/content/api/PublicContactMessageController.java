package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.content.dto.PublicContactMessageRequest;
import com.ikal.ops.content.dto.PublicContactMessageSubmissionResponse;
import com.ikal.ops.content.service.PublicContactMessageSubmissionService;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous contact-message endpoint defined by SKB v3 section 31.5. */
@RestController
@RequestMapping("/api/v1/public/contact-messages")
public class PublicContactMessageController {
    private final PublicContactMessageSubmissionService submissions;

    public PublicContactMessageController(PublicContactMessageSubmissionService submissions) {
        this.submissions = Objects.requireNonNull(submissions, "submissions is required");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PublicContactMessageSubmissionResponse> submit(
            @Valid @RequestBody PublicContactMessageRequest request) {
        return ApiResponse.success(submissions.submit(request, clientIp()));
    }

    private static String clientIp() {
        return RequestContextHolder.get()
                .map(context -> context.ipAddress())
                .filter(Objects::nonNull)
                .orElse("unknown");
    }
}
