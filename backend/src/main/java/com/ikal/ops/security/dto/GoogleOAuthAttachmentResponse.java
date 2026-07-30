package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.LoginProvider;
import java.util.UUID;

public record GoogleOAuthAttachmentResponse(
        UUID identityId,
        LoginProvider provider,
        String email,
        boolean verified) {
}
