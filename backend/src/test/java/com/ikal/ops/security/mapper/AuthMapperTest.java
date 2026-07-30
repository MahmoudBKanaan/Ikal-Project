package com.ikal.ops.security.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserType;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class AuthMapperTest {

    private static final Instant NOW = Instant.parse("2026-07-13T10:00:00Z");
    private final AuthMapper mapper = Mappers.getMapper(AuthMapper.class);

    @Test
    void mapsInternalLoginWithoutCredentialMaterial() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AppUser user = new AppUser(companyId, "admin@ikal.sa", "Admin", UserType.INTERNAL);
        setId(user, userId);
        PasswordCredential credential = new PasswordCredential(
                userId, "$2a$12$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ12", NOW, true);

        var response = mapper.toLoginResponse(user, credential, true);

        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.userType()).isEqualTo(UserType.INTERNAL);
        assertThat(response.mfaRequired()).isTrue();
        assertThat(response.passwordResetRequired()).isTrue();
        assertThat(response.getClass().getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("password", "passwordHash");
    }

    @Test
    void mapsRegistrationAndCustomerLoginFromDomainState() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        AppUser user = new AppUser(companyId, "customer@example.com", "Customer", UserType.CUSTOMER);
        Customer customer = new Customer(
                companyId, userId, "Customer", "+966500000000", "customer@example.com");
        setId(user, userId);
        setId(customer, customerId);

        var registration = mapper.toRegistrationResponse(user, customer, true);
        var login = mapper.toCustomerLoginResponse(user, customer, false);

        assertThat(registration.userId()).isEqualTo(userId);
        assertThat(registration.customerId()).isEqualTo(customerId);
        assertThat(registration.userType()).isEqualTo(UserType.CUSTOMER);
        assertThat(registration.customerStatus()).isEqualTo(customer.getStatus());
        assertThat(registration.emailVerificationRequired()).isTrue();
        assertThat(login.userId()).isEqualTo(userId);
        assertThat(login.customerId()).isEqualTo(customerId);
        assertThat(login.ikalCompanyId()).isEqualTo(companyId);
    }

    @Test
    void mapsVerifiedProviderIdentityWithoutProviderToken() throws Exception {
        UUID identityId = UUID.randomUUID();
        UserIdentity identity = new UserIdentity(
                UUID.randomUUID(), LoginProvider.GOOGLE, "google-subject", "user@example.com",
                null, true, NOW);
        setId(identity, identityId);

        var google = mapper.toGoogleAttachmentResponse(identity);
        var apple = mapper.toAppleAttachmentResponse(identity);

        assertThat(google.identityId()).isEqualTo(identityId);
        assertThat(google.provider()).isEqualTo(LoginProvider.GOOGLE);
        assertThat(google.email()).isEqualTo("user@example.com");
        assertThat(google.verified()).isTrue();
        assertThat(apple.identityId()).isEqualTo(identityId);
        assertThat(google.getClass().getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("idToken", "providerSubject");
    }

    @Test
    void mapsOtpChallengeWithoutOtpOrHash() throws Exception {
        UUID verificationId = UUID.randomUUID();
        Instant expiresAt = NOW.plusSeconds(300);
        OtpVerification verification = new OtpVerification(
                "+966500000000", "LOGIN", "$2a$10$01234567890123456789012345678901234567890123456789012",
                expiresAt, "127.0.0.1");
        setId(verification, verificationId);

        var response = mapper.toOtpChallengeResponse(verification);

        assertThat(response.verificationId()).isEqualTo(verificationId);
        assertThat(response.expiresAt()).isEqualTo(expiresAt);
        assertThat(response.getClass().getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("otp", "otpHash", "phone", "ipAddress");
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field;
        try {
            field = entity.getClass().getDeclaredField("id");
        } catch (NoSuchFieldException exception) {
            field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        }
        field.setAccessible(true);
        field.set(entity, id);
    }
}
