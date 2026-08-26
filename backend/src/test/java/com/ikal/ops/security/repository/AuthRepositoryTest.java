package com.ikal.ops.security.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.OtpStatus;
import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.PasswordResetTokenStatus;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.support.BaseIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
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
@ContextConfiguration(classes = AuthRepositoryTest.TestApplication.class)
class AuthRepositoryTest extends BaseIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-07-13T12:00:00Z");

    private final AppUserRepository appUserRepository;
    private final UserIdentityRepository identityRepository;
    private final PasswordCredentialRepository credentialRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final OtpVerificationRepository otpRepository;
    private final TestEntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    AuthRepositoryTest(
            AppUserRepository appUserRepository,
            UserIdentityRepository identityRepository,
            PasswordCredentialRepository credentialRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository resetTokenRepository,
            OtpVerificationRepository otpRepository,
            TestEntityManager entityManager,
            JdbcTemplate jdbcTemplate) {
        this.appUserRepository = appUserRepository;
        this.identityRepository = identityRepository;
        this.credentialRepository = credentialRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.otpRepository = otpRepository;
        this.entityManager = entityManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void findsOnlyVerifiedLocalIdentityByCaseInsensitiveEmailAndLoadsHashedCredential() {
        AppUser user = createUser("repo-login@example.com");
        UserIdentity verified = identityRepository.save(new UserIdentity(
                user.getId(), LoginProvider.LOCAL_PASSWORD, "repo-login@example.com",
                "repo-login@example.com", null, true, NOW));
        identityRepository.save(new UserIdentity(
                user.getId(), LoginProvider.GOOGLE, "google-unverified-" + UUID.randomUUID(),
                "other@example.com", null, false, NOW));
        PasswordCredential credential = credentialRepository.save(new PasswordCredential(
                user.getId(), "$2a$12$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ12", NOW, true));
        entityManager.flush();
        entityManager.clear();

        assertThat(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                        LoginProvider.LOCAL_PASSWORD, "REPO-LOGIN@EXAMPLE.COM"))
                .map(UserIdentity::getId)
                .contains(verified.getId());
        assertThat(identityRepository.findByProviderAndProviderSubject(
                        LoginProvider.LOCAL_PASSWORD, "repo-login@example.com"))
                .map(UserIdentity::getUserId)
                .contains(user.getId());
        assertThat(credentialRepository.findById(user.getId()))
                .get()
                .satisfies(stored -> {
                    assertThat(stored.getPasswordHash()).isEqualTo(credential.getPasswordHash());
                    assertThat(stored.getPasswordHash()).doesNotContain("plaintext-password");
                    assertThat(stored.isForceReset()).isTrue();
                });
    }

    @Test
    void findsCustomerPasswordLoginCandidateByEmailPhoneOrNormalizedArabicName() {
        UUID companyId = createCompany();
        AppUser customer = new AppUser(
                companyId, "customer-login@example.com", "عَمِيل لُقْمَة", UserType.CUSTOMER);
        customer.changePhone("+966551234567");
        customer = appUserRepository.save(customer);
        identityRepository.save(new UserIdentity(
                customer.getId(), LoginProvider.LOCAL_PASSWORD, customer.getEmail(),
                customer.getEmail(), customer.getPhone(), true, NOW));
        entityManager.flush();
        entityManager.clear();

        assertThat(appUserRepository.findCustomerLoginCandidates(
                        "CUSTOMER-LOGIN@EXAMPLE.COM", null, null))
                .extracting(AppUser::getId).containsExactly(customer.getId());
        assertThat(appUserRepository.findCustomerLoginCandidates(
                        "+966551234567", "+966551234567", null))
                .extracting(AppUser::getId).containsExactly(customer.getId());
        assertThat(appUserRepository.findCustomerLoginCandidates(
                        "عميل لقمة", null, "عميل لقمه"))
                .extracting(AppUser::getId).containsExactly(customer.getId());
        assertThat(identityRepository.existsByUserIdAndProviderAndVerifiedTrue(
                customer.getId(), LoginProvider.LOCAL_PASSWORD)).isTrue();
    }

    @Test
    void emailLoginDoesNotCollideWithAnotherCustomersDisplayName() {
        UUID companyId = createCompany();
        AppUser emailOwner = appUserRepository.save(new AppUser(
                companyId, "reset-owner@example.com", "Reset Owner", UserType.CUSTOMER));
        appUserRepository.save(new AppUser(
                companyId, "other-customer@example.com", "reset-owner@example.com", UserType.CUSTOMER));
        entityManager.flush();
        entityManager.clear();

        assertThat(appUserRepository.findCustomerLoginCandidates(
                        "reset-owner@example.com", null, null))
                .extracting(AppUser::getId)
                .containsExactly(emailOwner.getId());
    }

    @Test
    void findsUnverifiedLocalIdentityForPasswordResetDelivery() {
        AppUser user = createUser("pending-reset@example.com");
        UserIdentity identity = identityRepository.save(new UserIdentity(
                user.getId(), LoginProvider.LOCAL_PASSWORD, user.getEmail(),
                user.getEmail(), user.getPhone(), false, NOW));
        entityManager.flush();
        entityManager.clear();

        assertThat(identityRepository.findByProviderAndEmailIgnoreCase(
                        LoginProvider.LOCAL_PASSWORD, "PENDING-RESET@EXAMPLE.COM"))
                .map(UserIdentity::getId)
                .contains(identity.getId());
        assertThat(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "pending-reset@example.com")).isEmpty();
    }

    @Test
    void refreshRepositoryFindsHashesFamiliesActiveSessionsAndLockedToken() {
        AppUser user = createUser("repo-refresh@example.com");
        UUID familyId = UUID.randomUUID();
        RefreshToken active = refreshTokenRepository.save(new RefreshToken(
                user.getId(), "a".repeat(64), familyId, NOW, NOW.plusSeconds(3600)));
        RefreshToken revoked = refreshTokenRepository.save(new RefreshToken(
                user.getId(), "b".repeat(64), familyId, NOW, NOW.plusSeconds(3600)));
        revoked.revoke(NOW.plusSeconds(60), "LOGOUT");
        refreshTokenRepository.save(revoked);
        entityManager.flush();
        entityManager.clear();

        assertThat(refreshTokenRepository.findByTokenHash("a".repeat(64)))
                .map(RefreshToken::getId).contains(active.getId());
        assertThat(refreshTokenRepository.findLockedByTokenHash("a".repeat(64)))
                .map(RefreshToken::getId).contains(active.getId());
        assertThat(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(user.getId()))
                .extracting(RefreshToken::getId).containsExactly(active.getId());
        assertThat(refreshTokenRepository.findByTokenFamilyId(familyId))
                .extracting(RefreshToken::getId).containsExactlyInAnyOrder(active.getId(), revoked.getId());
    }

    @Test
    void passwordResetRepositoryQueriesOnlyRequestedLifecycleAndExpirationWindow() {
        AppUser user = createUser("repo-reset@example.com");
        PasswordResetToken expiredPending = resetTokenRepository.save(new PasswordResetToken(
                user.getId(), "c".repeat(64), NOW.minusSeconds(600), NOW.minusSeconds(1), "127.0.0.1"));
        PasswordResetToken futurePending = resetTokenRepository.save(new PasswordResetToken(
                user.getId(), "d".repeat(64), NOW, NOW.plusSeconds(1800), null));
        PasswordResetToken used = resetTokenRepository.save(new PasswordResetToken(
                user.getId(), "e".repeat(64), NOW.minusSeconds(600), NOW.plusSeconds(1800), null));
        used.use(NOW.minusSeconds(10));
        resetTokenRepository.save(used);
        entityManager.flush();
        entityManager.clear();

        assertThat(resetTokenRepository.findByTokenHash("c".repeat(64)))
                .map(PasswordResetToken::getId).contains(expiredPending.getId());
        assertThat(resetTokenRepository.findByUserIdAndStatus(user.getId(), PasswordResetTokenStatus.PENDING))
                .extracting(PasswordResetToken::getId)
                .containsExactlyInAnyOrder(expiredPending.getId(), futurePending.getId());
        assertThat(resetTokenRepository.findByStatusAndExpiresAtLessThanEqual(
                        PasswordResetTokenStatus.PENDING, NOW))
                .extracting(PasswordResetToken::getId).containsExactly(expiredPending.getId());
    }

    @Test
    void otpRepositorySupportsLockedConsumptionAndPendingExpiryQueries() {
        OtpVerification expired = otpRepository.save(new OtpVerification(
                "966500000001", "LOGIN", "$2a$10$01234567890123456789012345678901234567890123456789012",
                NOW.minusSeconds(1), "127.0.0.1"));
        OtpVerification future = otpRepository.save(new OtpVerification(
                "966500000002", "LOGIN", "$2a$10$11234567890123456789012345678901234567890123456789012",
                NOW.plusSeconds(300), null));
        entityManager.flush();
        entityManager.clear();

        assertThat(otpRepository.findLockedById(future.getId()))
                .map(OtpVerification::getStatus).contains(OtpStatus.PENDING);
        assertThat(otpRepository.findByPhoneAndPurposeAndStatus(
                        "966500000002", "LOGIN", OtpStatus.PENDING))
                .extracting(OtpVerification::getId).containsExactly(future.getId());
        assertThat(otpRepository.findByStatusAndExpiresAtLessThanEqual(OtpStatus.PENDING, NOW))
                .extracting(OtpVerification::getId).containsExactly(expired.getId());
    }

    private AppUser createUser(String email) {
        return appUserRepository.save(new AppUser(createCompany(), email, "Repository User"));
    }

    private UUID createCompany() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO ikal_companies (
                    name_en, name_ar, code, country_code, timezone, default_currency, status
                ) VALUES (?, ?, ?, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                "Auth Repository Company",
                "Auth Repository Company AR",
                "AUTH-REPO-" + UUID.randomUUID());
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
