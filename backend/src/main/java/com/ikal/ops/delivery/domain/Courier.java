package com.ikal.ops.delivery.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "delivery_couriers")
public class Courier extends IkalScopedEntity {
    @Column(name = "outlet_id", nullable = false) private UUID outletId;
    @Column(name = "employee_id") private UUID employeeId;
    @Column(name = "user_id") private UUID userId;
    @Column(name = "code", nullable = false, length = 80) private String code;
    @Column(name = "display_name", nullable = false, length = 255) private String displayName;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20) private CourierStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "availability", nullable = false, length = 20) private CourierAvailability availability;

    protected Courier() {}
    public Courier(UUID companyId, UUID outletId, UUID employeeId, UUID userId,
            String code, String displayName) {
        super(companyId);
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        if (employeeId == null && userId == null) throw new IllegalArgumentException("employeeId or userId is required");
        this.employeeId = employeeId;
        this.userId = userId;
        this.code = text(code, "code is required").toUpperCase(Locale.ROOT);
        this.displayName = text(displayName, "displayName is required");
        this.status = CourierStatus.ACTIVE;
        this.availability = CourierAvailability.AVAILABLE;
    }
    public void update(UUID outletId, String displayName, CourierStatus status, CourierAvailability availability) {
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.displayName = text(displayName, "displayName is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.availability = Objects.requireNonNull(availability, "availability is required");
        if (status == CourierStatus.INACTIVE && availability == CourierAvailability.ASSIGNED) {
            throw new IllegalStateException("an assigned courier cannot be deactivated");
        }
    }
    public void assign() {
        if (status != CourierStatus.ACTIVE || availability != CourierAvailability.AVAILABLE) throw new IllegalStateException("courier is not available");
        availability = CourierAvailability.ASSIGNED;
    }
    public void release() { if (status == CourierStatus.ACTIVE) availability = CourierAvailability.AVAILABLE; }
    private static String text(String value, String message) { if (!StringUtils.hasText(value)) throw new IllegalArgumentException(message); return value.trim(); }
    public UUID getOutletId() { return outletId; }
    public UUID getEmployeeId() { return employeeId; }
    public UUID getUserId() { return userId; }
    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }
    public CourierStatus getStatus() { return status; }
    public CourierAvailability getAvailability() { return availability; }
}
