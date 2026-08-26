package com.ikal.ops.notification.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.support.BaseIntegrationTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class CustomerPushNotificationMigrationIT extends BaseIntegrationTest {
    @Test
    void migratesPreferencesDevicesDeliveriesAndBilingualTemplates() throws Exception {
        Flyway.configure().dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        postgresJdbcUrl(), postgresUsername(), postgresPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet tables = statement.executeQuery("""
                    SELECT to_regclass('customer_notification_preferences'),
                           to_regclass('customer_push_devices'),
                           to_regclass('notification_push_deliveries')
                    """)) {
                assertThat(tables.next()).isTrue();
                assertThat(tables.getString(1)).isNotNull();
                assertThat(tables.getString(2)).isNotNull();
                assertThat(tables.getString(3)).isNotNull();
            }
            try (ResultSet templates = statement.executeQuery("""
                    SELECT count(*), count(*) FILTER (
                        WHERE title_en <> '' AND title_ar <> '' AND body_en <> '' AND body_ar <> '')
                    FROM notification_templates
                    WHERE code IN ('ORDER_PICKUP_READY_PUSH', 'ORDER_OUT_FOR_DELIVERY_PUSH',
                                   'ORDER_COMPLETED_PUSH', 'NEW_OFFER_PUSH')
                    """)) {
                assertThat(templates.next()).isTrue();
                assertThat(templates.getInt(1)).isEqualTo(4);
                assertThat(templates.getInt(2)).isEqualTo(4);
            }
        }
    }
}
