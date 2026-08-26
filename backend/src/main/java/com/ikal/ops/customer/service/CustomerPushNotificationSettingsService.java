package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerNotificationPreferencesResponse;
import com.ikal.ops.customer.dto.CustomerPushDeviceResponse;
import com.ikal.ops.customer.dto.RegisterCustomerPushDeviceRequest;
import com.ikal.ops.customer.dto.UpdateCustomerNotificationPreferencesRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerPushNotificationSettingsService {
    private final JdbcTemplate jdbc;
    private final CustomerRepository customers;

    public CustomerPushNotificationSettingsService(JdbcTemplate jdbc, CustomerRepository customers) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
        this.customers = Objects.requireNonNull(customers, "customers is required");
    }

    @Transactional
    public CustomerNotificationPreferencesResponse get(CurrentUser user) {
        Customer customer = customer(user);
        ensurePreference(customer.getId());
        return readPreference(customer.getId());
    }

    @Transactional
    public CustomerNotificationPreferencesResponse update(
            UpdateCustomerNotificationPreferencesRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Customer customer = customer(user);
        String locale = normalizeLocale(request.preferredLocale());
        jdbc.update("""
                INSERT INTO customer_notification_preferences
                    (customer_id, notifications_enabled, preferred_locale)
                VALUES (?, ?, ?)
                ON CONFLICT (customer_id) DO UPDATE SET
                    notifications_enabled = EXCLUDED.notifications_enabled,
                    preferred_locale = EXCLUDED.preferred_locale,
                    updated_at = now(), version = customer_notification_preferences.version + 1
                """, customer.getId(), request.notificationsEnabled(), locale);
        if (!request.notificationsEnabled()) {
            jdbc.update("""
                    UPDATE customer_push_devices SET active = FALSE,
                        updated_at = now(), version = version + 1
                    WHERE customer_id = ? AND active = TRUE
                    """, customer.getId());
        }
        return readPreference(customer.getId());
    }

    @Transactional
    public CustomerPushDeviceResponse register(
            RegisterCustomerPushDeviceRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Customer customer = customer(user);
        ensurePreference(customer.getId());
        CustomerNotificationPreferencesResponse preference = readPreference(customer.getId());
        String locale = normalizeLocale(request.locale());
        UUID id = jdbc.query("SELECT id FROM customer_push_devices WHERE expo_push_token = ?",
                        (rs, row) -> rs.getObject(1, UUID.class), request.token().trim())
                .stream().findFirst().orElse(UUID.randomUUID());
        jdbc.update("""
                INSERT INTO customer_push_devices
                    (id, customer_id, expo_push_token, platform, locale, active)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (expo_push_token) DO UPDATE SET
                    customer_id = EXCLUDED.customer_id,
                    platform = EXCLUDED.platform,
                    locale = EXCLUDED.locale,
                    active = EXCLUDED.active,
                    last_registered_at = now(), updated_at = now(),
                    version = customer_push_devices.version + 1
                """, id, customer.getId(), request.token().trim(),
                request.platform().toUpperCase(Locale.ROOT), locale,
                preference.notificationsEnabled());
        return new CustomerPushDeviceResponse(id, request.platform().toUpperCase(Locale.ROOT),
                locale, preference.notificationsEnabled());
    }

    @Transactional
    public void unregister(UUID deviceId, CurrentUser user) {
        Customer customer = customer(user);
        int updated = jdbc.update("""
                UPDATE customer_push_devices SET active = FALSE, updated_at = now(),
                    version = version + 1
                WHERE id = ? AND customer_id = ?
                """, deviceId, customer.getId());
        if (updated == 0) {
            throw NotFoundOrAccessDeniedException.forResource("push device");
        }
    }

    private Customer customer(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        return customers.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }

    private void ensurePreference(UUID customerId) {
        jdbc.update("""
                INSERT INTO customer_notification_preferences (customer_id)
                VALUES (?) ON CONFLICT (customer_id) DO NOTHING
                """, customerId);
    }

    private CustomerNotificationPreferencesResponse readPreference(UUID customerId) {
        List<CustomerNotificationPreferencesResponse> rows = jdbc.query("""
                SELECT notifications_enabled, preferred_locale
                FROM customer_notification_preferences WHERE customer_id = ?
                """, (rs, row) -> new CustomerNotificationPreferencesResponse(
                rs.getBoolean("notifications_enabled"), rs.getString("preferred_locale")), customerId);
        return rows.getFirst();
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || (!locale.equals("ar") && !locale.equals("en"))) {
            throw new IllegalArgumentException("preferredLocale must be ar or en");
        }
        return locale;
    }
}
