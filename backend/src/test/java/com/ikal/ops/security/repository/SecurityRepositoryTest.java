package com.ikal.ops.security.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.domain.RolePermission;
import com.ikal.ops.security.domain.UserAccessScope;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserRole;
import com.ikal.ops.support.BaseIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = AppUser.class)
@EnableJpaRepositories(basePackageClasses = AppUserRepository.class)
@ContextConfiguration(classes = SecurityRepositoryTest.TestApplication.class)
class SecurityRepositoryTest extends BaseIntegrationTest {

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRoleRepository userRoleRepository;
    private final AccessScopeRepository accessScopeRepository;
    private final UserAccessScopeRepository userAccessScopeRepository;
    private final UserIdentityRepository userIdentityRepository;
    private final TestEntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    SecurityRepositoryTest(
            AppUserRepository appUserRepository,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            RolePermissionRepository rolePermissionRepository,
            UserRoleRepository userRoleRepository,
            AccessScopeRepository accessScopeRepository,
            UserAccessScopeRepository userAccessScopeRepository,
            UserIdentityRepository userIdentityRepository,
            TestEntityManager entityManager,
            JdbcTemplate jdbcTemplate) {
        this.appUserRepository = appUserRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRoleRepository = userRoleRepository;
        this.accessScopeRepository = accessScopeRepository;
        this.userAccessScopeRepository = userAccessScopeRepository;
        this.userIdentityRepository = userIdentityRepository;
        this.entityManager = entityManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void scopedSecurityRepositoriesFindOnlyAccessibleRows() {
        UUID companyId = insertCompany("SEC-REPO-A");
        UUID otherCompanyId = insertCompany("SEC-REPO-B");
        AppUser activeUser = appUserRepository.save(new AppUser(
                companyId,
                "active@example.com",
                "Active User"));
        AppUser deletedUser = new AppUser(
                companyId,
                "deleted@example.com",
                "Deleted User");
        appUserRepository.save(deletedUser);
        entityManager.flush();

        UserIdentity identity = userIdentityRepository.save(new UserIdentity(
                activeUser.getId(),
                LoginProvider.GOOGLE,
                "google|" + UUID.randomUUID(),
                activeUser.getEmail(),
                null,
                true,
                Instant.now()));
        deletedUser.markDeleted(UUID.randomUUID());
        Role role = roleRepository.save(new Role(companyId, "security.manager." + UUID.randomUUID(), "Manager", null));
        AccessScope scope = accessScopeRepository.save(new AccessScope(
                companyId,
                ScopeType.IKAL_COMPANY,
                companyId,
                "Company Scope",
                null));
        entityManager.flush();
        entityManager.clear();

        assertThat(userIdentityRepository.findByProviderAndProviderSubject(
                        identity.getProvider(), identity.getProviderSubject()))
                .map(UserIdentity::getUserId)
                .contains(activeUser.getId());
        assertThat(userIdentityRepository.findByUserId(activeUser.getId()))
                .extracting(UserIdentity::getId)
                .containsExactly(identity.getId());

        assertThat(appUserRepository.findAccessibleById(activeUser.getId(), companyId)).isPresent();
        assertThat(appUserRepository.findAccessibleById(activeUser.getId(), otherCompanyId)).isEmpty();
        assertThat(appUserRepository.findAccessibleById(deletedUser.getId(), companyId)).isEmpty();
        assertThat(appUserRepository.searchAccessible(companyId, "active"))
                .extracting(AppUser::getId)
                .containsExactly(activeUser.getId());
        assertThat(appUserRepository.existsByIdAndScope(activeUser.getId(), companyId)).isTrue();

        assertThat(roleRepository.findAccessibleById(role.getId(), companyId)).isPresent();
        assertThat(roleRepository.searchAccessible(companyId, "manager"))
                .extracting(Role::getId)
                .containsExactly(role.getId());
        assertThat(roleRepository.searchAccessible(companyId, null))
                .extracting(Role::getId)
                .containsExactly(role.getId());
        assertThat(roleRepository.existsByIdAndScope(role.getId(), otherCompanyId)).isFalse();

        assertThat(accessScopeRepository.findAccessibleById(scope.getId(), companyId)).isPresent();
        assertThat(accessScopeRepository.findByIkalCompanyIdAndScopeTypeAndScopeId(
                companyId,
                ScopeType.IKAL_COMPANY,
                companyId)).isPresent();
        assertThat(accessScopeRepository
                        .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(companyId))
                .extracting(AccessScope::getId)
                .containsExactly(scope.getId());
        assertThat(accessScopeRepository.searchAccessible(companyId, "company"))
                .extracting(AccessScope::getId)
                .containsExactly(scope.getId());
        assertThat(accessScopeRepository.existsByIdAndScope(scope.getId(), companyId)).isTrue();
    }

    @Test
    void securityLookupAndJoinRepositoriesPersistAssignments() {
        UUID companyId = insertCompany("SEC-REPO-C");
        AppUser user = appUserRepository.save(new AppUser(
                companyId,
                "assignment@example.com",
                "Assignment User"));
        Role role = roleRepository.save(new Role(companyId, "security.admin." + UUID.randomUUID(), "Admin", null));
        Permission permission = permissionRepository.save(new Permission(
                "security.user.manage." + UUID.randomUUID(),
                "security",
                "user",
                "manage"));
        AccessScope scope = accessScopeRepository.save(new AccessScope(
                companyId,
                ScopeType.IKAL_COMPANY,
                companyId,
                "Company Scope",
                null));
        entityManager.flush();

        RolePermission rolePermission = rolePermissionRepository.save(
                new RolePermission(role.getId(), permission.getId()));
        UserRole userRole = userRoleRepository.save(new UserRole(user.getId(), role.getId()));
        UserAccessScope userAccessScope = userAccessScopeRepository.save(
                new UserAccessScope(user.getId(), scope.getId()));
        entityManager.flush();
        entityManager.clear();

        assertThat(permissionRepository.findByCode(permission.getCode())).isPresent();
        assertThat(permissionRepository.findByDomainAndResource("security", "user"))
                .extracting(Permission::getId)
                .contains(permission.getId());
        assertThat(rolePermissionRepository.findByRoleId(role.getId()))
                .extracting(RolePermission::getId)
                .containsExactly(rolePermission.getId());
        assertThat(rolePermissionRepository.existsByRoleIdAndPermissionId(role.getId(), permission.getId())).isTrue();
        assertThat(userRoleRepository.findByUserIdAndRoleId(user.getId(), role.getId()))
                .map(UserRole::getId)
                .contains(userRole.getId());
        assertThat(userAccessScopeRepository.findByUserIdAndAccessScopeId(user.getId(), scope.getId()))
                .map(UserAccessScope::getId)
                .contains(userAccessScope.getId());
    }

    private UUID insertCompany(String codePrefix) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO ikal_companies (
                    name_en, name_ar, code, country_code, timezone, default_currency, status
                )
                VALUES (?, ?, ?, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                codePrefix + " Company",
                codePrefix + " Company AR",
                codePrefix + "-" + UUID.randomUUID());
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
