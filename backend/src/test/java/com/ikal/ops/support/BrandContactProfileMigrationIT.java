package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;

class BrandContactProfileMigrationIT extends BaseIntegrationTest {

    @Test
    void seedsBrandOwnedContactDestinationsAndRejectsPlaceholders() throws Exception {
        String databaseName = "ikal_brand_contact_" + UUID.randomUUID().toString().replace("-", "");
        createIsolatedDatabase(databaseName);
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
            try (ResultSet count = statement.executeQuery("""
                    SELECT count(*) FROM brand_contact_profiles
                    WHERE deleted_at IS NULL
                    """)) {
                assertThat(count.next()).isTrue();
                assertThat(count.getInt(1)).isEqualTo(4);
            }

            try (PreparedStatement query = connection.prepareStatement("""
                    SELECT profile.phone, profile.email, profile.google_maps_url,
                           profile.instagram_url, profile.tiktok_url, profile.snapchat_url
                    FROM brand_contact_profiles profile
                    JOIN brands brand ON brand.id = profile.brand_id
                    WHERE brand.brand_code = 'LUQMA' AND profile.deleted_at IS NULL
                    """);
                    ResultSet result = query.executeQuery()) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("phone")).isEqualTo("+966172268400");
                assertThat(result.getString("email")).isEqualTo("hello.luqma@ikal.sa");
                assertThat(result.getString("google_maps_url")).contains("google.com/maps/search");
                assertThat(result.getString("google_maps_url")).contains("Luqma");
                assertThat(result.getString("instagram_url")).isEqualTo("https://www.instagram.com/luqma.ikal");
                assertThat(result.getString("tiktok_url")).isEqualTo("https://www.tiktok.com/@luqma.ikal");
                assertThat(result.getString("snapchat_url")).isEqualTo("https://www.snapchat.com/add/luqma.ikal");
            }

            assertThatThrownBy(() -> {
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO brand_contact_profiles (
                            ikal_company_id, brand_id, phone, email,
                            google_maps_url, instagram_url, tiktok_url, snapchat_url
                        )
                        SELECT ikal_company_id, id, '+15555550100', 'hello@example.com',
                               'https://example.com', 'https://example.com',
                               'https://example.com', 'https://example.com'
                        FROM brands WHERE brand_code = 'LUQMA'
                        """)) {
                    insert.executeUpdate();
                }
            }).isInstanceOf(PSQLException.class)
                    .hasMessageContaining("ck_brand_contact_phone_saudi");
        }
    }
}
