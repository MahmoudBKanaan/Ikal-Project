package com.ikal.ops.security.mapper;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.dto.AppleOAuthAttachmentResponse;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordRegistrationResponse;
import com.ikal.ops.security.dto.GoogleOAuthAttachmentResponse;
import com.ikal.ops.security.dto.SaudiMobileLoginChallengeResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuthMapper {
    AuthMapper INSTANCE = Mappers.getMapper(AuthMapper.class);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "ikalCompanyId", source = "user.ikalCompanyId")
    @Mapping(target = "userType", source = "user.userType")
    @Mapping(target = "passwordResetRequired", source = "credential.forceReset")
    EmailPasswordLoginResponse toLoginResponse(
            AppUser user, PasswordCredential credential, boolean mfaRequired);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "ikalCompanyId", source = "user.ikalCompanyId")
    @Mapping(target = "accessToken", ignore = true)
    @Mapping(target = "refreshToken", ignore = true)
    @Mapping(target = "tokenType", ignore = true)
    @Mapping(target = "accessTokenExpiresAt", ignore = true)
    @Mapping(target = "refreshTokenExpiresAt", ignore = true)
    CustomerLoginResponse toCustomerLoginResponse(
            AppUser user, Customer customer, boolean passwordResetRequired);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "userType", source = "user.userType")
    @Mapping(target = "customerStatus", source = "customer.status")
    EmailPasswordRegistrationResponse toRegistrationResponse(
            AppUser user, Customer customer, boolean emailVerificationRequired);

    @Mapping(target = "identityId", source = "id")
    GoogleOAuthAttachmentResponse toGoogleAttachmentResponse(UserIdentity identity);

    @Mapping(target = "identityId", source = "id")
    AppleOAuthAttachmentResponse toAppleAttachmentResponse(UserIdentity identity);

    @Mapping(target = "verificationId", source = "id")
    @Mapping(target = "developmentOtp", ignore = true)
    SaudiMobileLoginChallengeResponse toOtpChallengeResponse(OtpVerification verification);
}
