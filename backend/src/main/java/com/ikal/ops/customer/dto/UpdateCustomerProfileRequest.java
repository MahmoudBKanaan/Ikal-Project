package com.ikal.ops.customer.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateCustomerProfileRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String fullName,
        @NotBlank @NoControlCharacters @CodePointLength(max = 50) String phone,
        @Email @NoControlCharacters @CodePointLength(max = 255) String email) {

    public UpdateCustomerProfileRequest {
        fullName = fullName == null ? null : fullName.trim();
        phone = phone == null ? null : phone.trim();
        email = email == null || email.isBlank() ? null : email.trim();
    }
}
