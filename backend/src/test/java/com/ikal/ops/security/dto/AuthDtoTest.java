package com.ikal.ops.security.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Entity;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class AuthDtoTest {

    private static final List<Class<?>> REQUEST_DTOS = List.of(
            EmailPasswordRegistrationRequest.class,
            EmailPasswordLoginRequest.class,
            CustomerPasswordLoginRequest.class,
            LogoutRequest.class,
            RefreshTokenRotationRequest.class,
            PasswordResetRequest.class,
            PasswordResetConfirmRequest.class,
            SaudiMobileLoginRequest.class,
            SaudiMobileLoginVerifyRequest.class,
            GoogleOAuthAttachmentRequest.class,
            AppleOAuthAttachmentRequest.class);

    private static final List<Class<?>> RESPONSE_DTOS = List.of(
            EmailPasswordRegistrationResponse.class,
            EmailPasswordLoginResponse.class,
            CustomerLoginResponse.class,
            LogoutResponse.class,
            RefreshTokenRotationResponse.class,
            PasswordResetRequestResponse.class,
            PasswordResetConfirmResponse.class,
            SaudiMobileLoginChallengeResponse.class,
            GoogleOAuthAttachmentResponse.class,
            AppleOAuthAttachmentResponse.class);

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void allAuthDtosAreApiRecordsAndNeverPersistenceEntities() {
        assertThat(java.util.stream.Stream.concat(REQUEST_DTOS.stream(), RESPONSE_DTOS.stream()))
                .allSatisfy(type -> {
                    assertThat(type.isRecord()).as(type.getSimpleName()).isTrue();
                    assertThat(type.getAnnotation(Entity.class)).isNull();
                    assertThat(type.getRecordComponents()).isNotEmpty();
                });
    }

    @Test
    void requiredAuthRequestFieldsAreValidated() {
        assertInvalidFields(new EmailPasswordRegistrationRequest("", "short", "", ""),
                "email", "password", "displayName", "phone");
        assertInvalidFields(new EmailPasswordLoginRequest("bad-email", ""), "email", "password");
        assertInvalidFields(new CustomerPasswordLoginRequest("", ""), "identifier", "password");
        assertInvalidFields(new LogoutRequest(""), "refreshToken");
        assertInvalidFields(new RefreshTokenRotationRequest(""), "refreshToken");
        assertInvalidFields(new PasswordResetRequest("bad-email"), "email");
        assertInvalidFields(new PasswordResetConfirmRequest("bad-email", "", "short"),
                "email", "token", "newPassword");
        assertInvalidFields(new SaudiMobileLoginRequest(""), "phone");
        assertInvalidFields(new SaudiMobileLoginVerifyRequest(null, "12ab"), "verificationId", "otp");
        assertInvalidFields(new GoogleOAuthAttachmentRequest(""), "idToken");
        assertInvalidFields(new AppleOAuthAttachmentRequest("", ""), "idToken", "nonce");
    }

    @Test
    void boundedAuthInputsRejectOversizedOrControlCharacterValues() {
        assertThat(validator.validate(new LogoutRequest("x".repeat(513)))).isNotEmpty();
        assertThat(validator.validate(new RefreshTokenRotationRequest("x".repeat(513)))).isNotEmpty();
        assertThat(validator.validate(new PasswordResetConfirmRequest(
                "user@example.com", "x".repeat(513), "a secure password"))).isNotEmpty();
        assertThat(validator.validate(new GoogleOAuthAttachmentRequest("x".repeat(8193)))).isNotEmpty();
        assertThat(validator.validate(new SaudiMobileLoginRequest("0500000000\n"))).isNotEmpty();
        assertThat(validator.validate(new AppleOAuthAttachmentRequest("token", "nonce\r"))).isNotEmpty();
    }

    @Test
    void passwordPolicyAcceptsEightTo1024UnicodeCharactersWithoutComplexityRules() {
        assertThat(validator.validate(new EmailPasswordRegistrationRequest(
                "user@example.com", "كلمةمرور", "Name", "+966500000000"))).isEmpty();
        assertThat(validator.validate(new EmailPasswordRegistrationRequest(
                "user@example.com", "abcdefgh", "Name", "+966500000000"))).isEmpty();
        assertThat(validator.validate(new EmailPasswordRegistrationRequest(
                "user@example.com", "x".repeat(1024), "Name", "+966500000000"))).isEmpty();
        assertThat(validator.validate(new EmailPasswordRegistrationRequest(
                "user@example.com", "x".repeat(7), "Name", "+966500000000"))).isNotEmpty();
        assertThat(validator.validate(new EmailPasswordRegistrationRequest(
                "user@example.com", " ".repeat(8), "Name", "+966500000000"))).isNotEmpty();
        assertThat(validator.validate(new EmailPasswordRegistrationRequest(
                "user@example.com", "x".repeat(1025), "Name", "+966500000000"))).isNotEmpty();
    }

    @Test
    void authResponsesNeverExposeCredentialHashesPasswordsOtpOrProviderTokens() {
        Set<String> forbidden = Set.of(
                "password", "passwordHash", "otp", "otpHash", "idToken", "nonce", "newPassword");

        assertThat(RESPONSE_DTOS).allSatisfy(type -> {
            Set<String> fields = Arrays.stream(type.getRecordComponents())
                    .map(RecordComponent::getName)
                    .collect(Collectors.toSet());
            assertThat(fields).as(type.getSimpleName()).doesNotContainAnyElementsOf(forbidden);
        });
    }

    private void assertInvalidFields(Object dto, String... expectedFields) {
        assertThat(validator.validate(dto))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains(expectedFields);
    }
}
