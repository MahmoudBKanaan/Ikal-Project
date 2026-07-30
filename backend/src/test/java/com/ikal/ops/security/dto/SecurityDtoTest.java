package com.ikal.ops.security.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import jakarta.persistence.Entity;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.lang.reflect.RecordComponent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SecurityDtoTest {

    private static final List<Class<?>> SECURITY_DTOS = List.of(
            CreateUserRequest.class,
            UpdateUserRequest.class,
            UserResponse.class,
            UserIdentityResponse.class,
            CreateRoleRequest.class,
            RoleResponse.class,
            AssignRoleRequest.class,
            AssignScopeRequest.class,
            PermissionResponse.class,
            AccessScopeResponse.class);

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void knowledgeBaseSecurityDtosArePlainRecords() {
        assertThat(SECURITY_DTOS)
                .allSatisfy(dto -> {
                    assertThat(dto.isRecord()).isTrue();
                    assertThat(dto.getAnnotation(Entity.class)).isNull();
                    assertThat(dto.getRecordComponents()).isNotEmpty();
                });
    }

    @Test
    void securityDtosExposeOnlyRecordAccessorApi() {
        assertThat(SECURITY_DTOS)
                .allSatisfy(dto -> {
                    Set<String> generatedMethodNames = new HashSet<>(Set.of("equals", "hashCode", "toString"));
                    for (RecordComponent component : dto.getRecordComponents()) {
                        generatedMethodNames.add(component.getName());
                    }

                    assertThat(dto.getDeclaredMethods())
                            .allSatisfy(method -> assertThat(generatedMethodNames)
                                    .as("%s declares only generated record methods", dto.getSimpleName())
                                    .contains(method.getName()));
                });
    }

    @Test
    void requestDtosDeclareValidationForRequiredFields() {
        assertThat(validator.validate(new CreateUserRequest(
                        null, "not-an-email", "", null, null, null, "", false)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder(
                        "ikalCompanyId",
                        "email",
                        "displayName",
                        "userType",
                        "loginProvider",
                        "providerSubject");

        assertThat(validator.validate(new CreateRoleRequest(null, "", "", null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("ikalCompanyId", "code", "nameEn");

        assertThat(validator.validate(new AssignRoleRequest(null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("roleId");

        assertThat(validator.validate(new AssignScopeRequest(null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("accessScopeId");
    }

    @Test
    void validRequestDtosPassValidation() {
        UUID companyId = UUID.randomUUID();

        assertThat(validator.validate(new CreateUserRequest(
                companyId,
                "user@example.com",
                "Security User",
                "+966500000000",
                UserType.INTERNAL,
                LoginProvider.GOOGLE,
                "google|123",
                true))).isEmpty();
        assertThat(validator.validate(new CreateRoleRequest(
                companyId,
                "security.admin",
                "Security Admin",
                "Security Admin AR"))).isEmpty();
        assertThat(validator.validate(new AssignRoleRequest(UUID.randomUUID()))).isEmpty();
        assertThat(validator.validate(new AssignScopeRequest(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void responseDtosCarryOnlyApiSafeSecurityValues() {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        UserResponse user = new UserResponse(
                id,
                companyId,
                "user@example.com",
                "+966500000000",
                "Security User",
                UserType.INTERNAL,
                UserStatus.ACTIVE,
                true,
                List.of(new UserIdentityResponse(
                        UUID.randomUUID(),
                        LoginProvider.GOOGLE,
                        "user@example.com",
                        null,
                        true,
                        java.time.Instant.parse("2026-07-13T10:00:00Z"))));
        RoleResponse role = new RoleResponse(
                id,
                companyId,
                "security.admin",
                "Security Admin",
                "Security Admin AR",
                RoleStatus.ACTIVE);
        PermissionResponse permission = new PermissionResponse(
                id,
                "security.user.manage",
                "security",
                "user",
                "manage",
                "Manage users",
                "Manage users AR");
        AccessScopeResponse scope = new AccessScopeResponse(
                id,
                companyId,
                ScopeType.IKAL_COMPANY,
                companyId,
                "Ikal Company",
                "Ikal Company AR");

        assertThat(user.userType()).isEqualTo(UserType.INTERNAL);
        assertThat(user.identities()).extracting(UserIdentityResponse::provider).containsExactly(LoginProvider.GOOGLE);
        assertThat(role.status()).isEqualTo(RoleStatus.ACTIVE);
        assertThat(permission.code()).isEqualTo("security.user.manage");
        assertThat(scope.scopeType()).isEqualTo(ScopeType.IKAL_COMPANY);
    }
}
