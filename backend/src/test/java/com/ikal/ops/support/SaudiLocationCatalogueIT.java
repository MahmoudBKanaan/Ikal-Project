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

class SaudiLocationCatalogueIT extends BaseIntegrationTest {

    @Test
    void loadsOfficialSnapshotAndEnforcesCanonicalAddressRules() throws Exception {
        String databaseName = "ikal_saudi_locations_" + UUID.randomUUID().toString().replace("-", "");
        createIsolatedDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(scalar(statement, "SELECT count(*) FROM saudi_cities")).isEqualTo(4581);
            assertThat(scalar(statement, "SELECT count(*) FROM saudi_neighborhoods")).isEqualTo(3732);
            assertThat(scalar(statement, """
                    SELECT count(*) FROM saudi_neighborhoods neighborhood
                    LEFT JOIN saudi_cities city ON city.id = neighborhood.city_id
                    WHERE city.id IS NULL
                    """)).isEqualTo(0);

            try (ResultSet abha = statement.executeQuery("""
                    SELECT id, name_ar, name_en FROM saudi_cities
                    WHERE official_code = '15'
                    """)) {
                assertThat(abha.next()).isTrue();
                assertThat(abha.getString("name_ar")).isEqualTo("ابها");
                assertThat(abha.getString("name_en")).isEqualTo("Abha");
            }

            try (ResultSet arabic = statement.executeQuery("""
                    SELECT name_ar FROM saudi_cities
                    WHERE normalized_search_text LIKE '%ابها%'
                    ORDER BY name_ar, official_code
                    LIMIT 5
                    """)) {
                assertThat(arabic.next()).isTrue();
                assertThat(arabic.getString(1)).isEqualTo("ابها");
            }

            try (ResultSet english = statement.executeQuery("""
                    SELECT name_en FROM saudi_cities
                    WHERE normalized_search_text LIKE '%riyadh%'
                    ORDER BY name_en, official_code
                    LIMIT 1
                    """)) {
                assertThat(english.next()).isTrue();
                assertThat(english.getString(1)).isEqualTo("Riyadh");
            }

            try (ResultSet neighborhoods = statement.executeQuery("""
                    SELECT count(*) FROM saudi_neighborhoods neighborhood
                    JOIN saudi_cities city ON city.id = neighborhood.city_id
                    WHERE city.official_code = '15'
                    """)) {
                assertThat(neighborhoods.next()).isTrue();
                assertThat(neighborhoods.getInt(1)).isEqualTo(43);
            }

            try (ResultSet leak = statement.executeQuery("""
                    SELECT count(*) FROM saudi_neighborhoods neighborhood
                    JOIN saudi_cities city ON city.id = neighborhood.city_id
                    WHERE city.official_code = '15'
                      AND neighborhood.normalized_search_text LIKE '%olaya%'
                    """)) {
                assertThat(leak.next()).isTrue();
                assertThat(leak.getInt(1)).isEqualTo(0);
            }

            UUID customerId = insertCustomer(statement);
            statement.execute("""
                    INSERT INTO customer_addresses (
                        customer_id, label, city, district, address_line
                    ) VALUES ('%s', 'Legacy Home', 'Abha', 'Al Nakheel', 'Street 1')
                    """.formatted(customerId));
            statement.execute("""
                    INSERT INTO customer_addresses (
                        customer_id, label, city, district, address_line, default_address
                    ) VALUES ('%s', 'Exact Riyadh', '  الرياض  ', 'حي العليا', 'King Fahd Road', false)
                    """.formatted(customerId));
            matchLegacyAddresses(statement);

            try (ResultSet unmatched = statement.executeQuery("""
                    SELECT location_resolution_status, city_id, neighborhood_id
                    FROM customer_addresses WHERE label = 'Legacy Home'
                    """)) {
                assertThat(unmatched.next()).isTrue();
                assertThat(unmatched.getString(1)).isEqualTo("UNRESOLVED");
                assertThat(unmatched.getObject(2)).isNull();
                assertThat(unmatched.getObject(3)).isNull();
            }

            try (ResultSet exact = statement.executeQuery("""
                    SELECT location_resolution_status, city, district
                    FROM customer_addresses WHERE label = 'Exact Riyadh'
                    """)) {
                assertThat(exact.next()).isTrue();
                assertThat(exact.getString(1)).isEqualTo("RESOLVED");
                assertThat(exact.getString(2)).isEqualTo("Riyadh");
                assertThat(exact.getString(3)).isEqualTo("Al Olaya Dist.");
            }

            UUID riyadhId = uuid(statement, "SELECT id FROM saudi_cities WHERE official_code = '15'");
            UUID olayaId = uuid(statement, """
                    SELECT id FROM saudi_neighborhoods
                    WHERE official_code = '10100003075'
                    """);
            assertThatThrownBy(() -> statement.execute("""
                    INSERT INTO customer_addresses (
                        customer_id, label, city, district, address_line,
                        city_id, neighborhood_id, location_resolution_status
                    ) VALUES (
                        '%s', 'Cross city', 'Abha', 'Al Olaya Dist.', 'Street',
                        '%s', '%s', 'RESOLVED')
                    """.formatted(customerId, riyadhId, olayaId)))
                    .hasMessageContaining("fk_customer_addresses_canonical_pair");

            statement.execute("""
                    INSERT INTO customer_addresses (
                        customer_id, label, city, district, address_line,
                        city_id, neighborhood_id, location_resolution_status, default_address
                    )
                    SELECT '%s', 'Canonical', city.name_en, neighborhood.name_en, 'Street 1',
                           city.id, neighborhood.id, 'RESOLVED', false
                    FROM saudi_cities city
                    JOIN saudi_neighborhoods neighborhood ON neighborhood.city_id = city.id
                    WHERE city.official_code = '15'
                      AND neighborhood.official_code = '10600015003'
                    """.formatted(customerId));

            try (ResultSet created = statement.executeQuery("""
                    SELECT location_resolution_status, city_id IS NOT NULL
                    FROM customer_addresses WHERE label = 'Canonical'
                    """)) {
                assertThat(created.next()).isTrue();
                assertThat(created.getString(1)).isEqualTo("RESOLVED");
                assertThat(created.getBoolean(2)).isTrue();
            }
        }
    }

    private static int scalar(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getInt(1);
        }
    }

    private static UUID uuid(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getObject(1, UUID.class);
        }
    }

    private static void matchLegacyAddresses(Statement statement) throws Exception {
        statement.execute("""
                WITH unique_city AS (
                    SELECT address.id AS address_id, (array_agg(city.id ORDER BY city.official_code))[1] AS city_id
                    FROM customer_addresses address
                    JOIN saudi_cities city
                      ON city.deleted_at IS NULL
                     AND (
                            btrim(address.city) = city.name_ar
                         OR lower(btrim(address.city)) = lower(city.name_en)
                         OR saudi_location_match_key(address.city)
                            = saudi_location_match_key(city.name_ar)
                         OR saudi_location_match_key(address.city)
                            = saudi_location_match_key(city.name_en)
                     )
                    WHERE address.location_resolution_status = 'UNRESOLVED'
                    GROUP BY address.id
                    HAVING COUNT(*) = 1
                ),
                neighborhood_matches AS (
                    SELECT city_match.address_id, city_match.city_id, neighborhood.id AS neighborhood_id,
                           COUNT(*) OVER (PARTITION BY city_match.address_id) AS match_count
                    FROM unique_city city_match
                    JOIN customer_addresses address ON address.id = city_match.address_id
                    JOIN saudi_neighborhoods neighborhood
                      ON neighborhood.city_id = city_match.city_id
                     AND neighborhood.deleted_at IS NULL
                     AND (
                            btrim(address.district) = neighborhood.name_ar
                         OR lower(btrim(address.district)) = lower(neighborhood.name_en)
                         OR saudi_location_match_key(address.district)
                            = saudi_location_match_key(neighborhood.name_ar)
                         OR saudi_location_match_key(address.district)
                            = saudi_location_match_key(neighborhood.name_en)
                     )
                )
                UPDATE customer_addresses address
                SET city_id = CASE WHEN match.match_count = 1 THEN match.city_id ELSE NULL END,
                    neighborhood_id = CASE WHEN match.match_count = 1 THEN match.neighborhood_id ELSE NULL END,
                    location_resolution_status = CASE WHEN match.match_count = 1 THEN 'RESOLVED' ELSE 'AMBIGUOUS' END,
                    city = CASE WHEN match.match_count = 1 THEN city.name_en ELSE address.city END,
                    district = CASE WHEN match.match_count = 1 THEN neighborhood.name_en ELSE address.district END
                FROM neighborhood_matches match
                JOIN saudi_cities city ON city.id = match.city_id
                JOIN saudi_neighborhoods neighborhood ON neighborhood.id = match.neighborhood_id
                WHERE address.id = match.address_id
                """);
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Location Customer', '+966500000019')
                RETURNING id
                """)) {
            assertThat(result.next()).isTrue();
            return result.getObject(1, UUID.class);
        }
    }
}
