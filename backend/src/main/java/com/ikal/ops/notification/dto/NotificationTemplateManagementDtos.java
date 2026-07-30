package com.ikal.ops.notification.dto;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class NotificationTemplateManagementDtos {
    private NotificationTemplateManagementDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 100) @Pattern(regexp = "[A-Za-z][A-Za-z0-9_]*") String code,
            @NotBlank @Size(max = 255) String titleEn,
            @NotBlank @Size(max = 255) String titleAr,
            @NotBlank @Size(max = 10000) String bodyEn,
            @NotBlank @Size(max = 10000) String bodyAr,
            @NotNull NotificationChannel channel) {
    }

    public record UpdateRequest(
            @NotBlank @Size(max = 255) String titleEn,
            @NotBlank @Size(max = 255) String titleAr,
            @NotBlank @Size(max = 10000) String bodyEn,
            @NotBlank @Size(max = 10000) String bodyAr,
            @NotNull NotificationChannel channel,
            @NotNull TemplateStatus status) {
    }

    public record Response(
            UUID id,
            String code,
            String titleEn,
            String titleAr,
            String bodyEn,
            String bodyAr,
            NotificationChannel channel,
            TemplateStatus status,
            Instant createdAt,
            Instant updatedAt) {
        public static Response from(NotificationTemplate template) {
            return new Response(template.getId(), template.getCode(), template.getTitleEn(),
                    template.getTitleAr(), template.getBodyEn(), template.getBodyAr(),
                    template.getChannel(), template.getStatus(), template.getCreatedAt(),
                    template.getUpdatedAt());
        }
    }
}
