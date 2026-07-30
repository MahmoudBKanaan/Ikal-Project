package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class OtpVerificationMigrationIT extends BaseIntegrationTest {

    @Test
    void migrationEnforcesOtpPurposesLifecycleAndNonnegativeAttempts() throws Exception {
        String databaseName = "ikal_otp_verification_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet result = statement.executeQuery(
                    """
                    INSERT INTO otp_verifications (phone, purpose, otp_hash, expires_at, ip_address)
                    VALUES ('+966500000000', 'LOGIN', '$argon2id$otp-hash', now() + interval '5 minutes', '127.0.0.1')
                    RETURNING attempts, max_attempts, status
                    """)) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt("attempts")).isZero();
                assertThat(result.getInt("max_attempts")).isEqualTo(5);
                assertThat(result.getString("status")).isEqualTo("PENDING");
            }

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (phone, purpose, otp_hash, expires_at, attempts, status)
                            VALUES ('+966500000001', 'TRANSFER', '$argon2id$test-hash', now(), 0, 'PENDING')
                            """))
                    .hasMessageContaining("ck_otp_verifications_purpose_valid");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (phone, purpose, otp_hash, expires_at, attempts, status)
                            VALUES ('+966500000002', 'PHONE_VERIFY', '$argon2id$test-hash', now(), -1, 'PENDING')
                            """))
                    .hasMessageContaining("ck_otp_verifications_attempts_non_negative");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (phone, purpose, otp_hash, expires_at, attempts, status)
                            VALUES ('+966500000003', 'PASSWORD_RESET', '$argon2id$test-hash', now(), 0, 'USED')
                            """))
                    .hasMessageContaining("ck_otp_verifications_status_valid");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (phone, purpose, otp_hash, expires_at, attempts, status)
                            VALUES ('+966500000004', 'LOGIN', '123456', now(), 0, 'PENDING')
                            """))
                    .hasMessageContaining("ck_otp_verifications_otp_hash_encoded");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (
                                phone, purpose, otp_hash, expires_at, attempts, max_attempts, status
                            ) VALUES (
                                '+966500000005', 'LOGIN', '$argon2id$test-hash', now(), 0, 0, 'PENDING'
                            )
                            """))
                    .hasMessageContaining("ck_otp_verifications_max_attempts_positive");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (
                                phone, purpose, otp_hash, expires_at, attempts, max_attempts, status
                            ) VALUES (
                                '+966500000006', 'LOGIN', '$argon2id$test-hash', now(), 6, 5, 'LOCKED'
                            )
                            """))
                    .hasMessageContaining("ck_otp_verifications_attempts_within_maximum");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (
                                phone, purpose, otp_hash, expires_at, attempts, max_attempts, status
                            ) VALUES (
                                '+966500000007', 'LOGIN', '$argon2id$test-hash', now(), 1, 5, 'LOCKED'
                            )
                            """))
                    .hasMessageContaining("ck_otp_verifications_status_attempts_consistent");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO otp_verifications (
                                phone, purpose, otp_hash, expires_at, attempts, max_attempts, status
                            ) VALUES (
                                '+966500000008', 'LOGIN', '$argon2id$test-hash', now(), 5, 5, 'PENDING'
                            )
                            """))
                    .hasMessageContaining("ck_otp_verifications_status_attempts_consistent");
        }
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
