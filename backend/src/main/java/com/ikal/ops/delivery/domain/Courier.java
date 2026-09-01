package com.ikal.ops.delivery.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "delivery_couriers")
public class Courier extends IkalScopedEntity {
    private static final Pattern E164 = Pattern.compile("^\\+[1-9][0-9]{7,14}$");
    @Column(name = "outlet_id", nullable = false) private UUID outletId;
    @Column(name = "employee_id") private UUID employeeId;
    @Column(name = "user_id") private UUID userId;
    @Column(name = "code", nullable = false, length = 80) private String code;
    @Column(name = "display_name", nullable = false, length = 255) private String displayName;
    @Column(name = "whatsapp_number", nullable = false, length = 16) private String whatsappNumber;
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20) private CarrierVehicleType vehicleType;
    @Column(name = "vehicle_registration", length = 50) private String vehicleRegistration;
    @Column(name = "notes", length = 1000) private String notes;
    @Column(name = "auto_assignment_enabled", nullable = false) private boolean autoAssignmentEnabled;
    @Column(name = "assignment_priority", nullable = false) private int assignmentPriority;
    @Column(name = "max_active_deliveries", nullable = false) private int maxActiveDeliveries;
    @Column(name = "last_assigned_at") private Instant lastAssignedAt;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20) private CourierStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "availability", nullable = false, length = 20) private CourierAvailability availability;

    protected Courier() {}

    public Courier(UUID companyId, UUID outletId, UUID employeeId, UUID userId,
            String code, String displayName, String whatsappNumber,
            CarrierVehicleType vehicleType, String vehicleRegistration, String notes,
            boolean autoAssignmentEnabled, int assignmentPriority, int maxActiveDeliveries) {
        super(companyId);
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.employeeId = employeeId;
        this.userId = userId;
        this.code = text(code, "code is required").toUpperCase(Locale.ROOT);
        this.displayName = text(displayName, "displayName is required");
        configure(whatsappNumber, vehicleType, vehicleRegistration, notes,
                autoAssignmentEnabled, assignmentPriority, maxActiveDeliveries);
        status = CourierStatus.ACTIVE;
        availability = CourierAvailability.AVAILABLE;
    }

    public void update(UUID outletId, String displayName, String whatsappNumber,
            CarrierVehicleType vehicleType, String vehicleRegistration, String notes,
            boolean autoAssignmentEnabled, int assignmentPriority, int maxActiveDeliveries,
            CourierStatus status, CourierAvailability availability, int activeDeliveries) {
        if (maxActiveDeliveries < activeDeliveries) {
            throw new IllegalStateException(
                    "carrier capacity cannot be lower than active deliveries");
        }
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.displayName = text(displayName, "displayName is required");
        configure(whatsappNumber, vehicleType, vehicleRegistration, notes,
                autoAssignmentEnabled, assignmentPriority, maxActiveDeliveries);
        this.status = Objects.requireNonNull(status, "status is required");
        this.availability = Objects.requireNonNull(availability, "availability is required");
        if (status == CourierStatus.INACTIVE && activeDeliveries > 0) {
            throw new IllegalStateException("an assigned carrier cannot be deactivated");
        }
        if (activeDeliveries >= maxActiveDeliveries && availability == CourierAvailability.AVAILABLE) {
            this.availability = CourierAvailability.ASSIGNED;
        }
    }

    public boolean canAcceptAutomaticAssignment(int activeDeliveries) {
        return status == CourierStatus.ACTIVE && availability == CourierAvailability.AVAILABLE
                && autoAssignmentEnabled && activeDeliveries < maxActiveDeliveries;
    }

    public boolean canAcceptManualAssignment(int activeDeliveries) {
        return status == CourierStatus.ACTIVE && availability != CourierAvailability.OFFLINE
                && activeDeliveries < maxActiveDeliveries;
    }

    public void recordAssignment(int activeDeliveriesAfterAssignment, Instant assignedAt) {
        if (status != CourierStatus.ACTIVE || availability == CourierAvailability.OFFLINE) {
            throw new IllegalStateException("carrier is not available");
        }
        if (activeDeliveriesAfterAssignment < 1 || activeDeliveriesAfterAssignment > maxActiveDeliveries) {
            throw new IllegalStateException("carrier assignment exceeds capacity");
        }
        availability = activeDeliveriesAfterAssignment >= maxActiveDeliveries
                ? CourierAvailability.ASSIGNED : CourierAvailability.AVAILABLE;
        lastAssignedAt = Objects.requireNonNull(assignedAt, "assignedAt is required");
    }

    public void release(int activeDeliveriesRemaining) {
        if (status == CourierStatus.ACTIVE && availability != CourierAvailability.OFFLINE) {
            availability = activeDeliveriesRemaining >= maxActiveDeliveries
                    ? CourierAvailability.ASSIGNED : CourierAvailability.AVAILABLE;
        }
    }

    private void configure(String number, CarrierVehicleType type, String registration,
            String notes, boolean autoEnabled, int priority, int capacity) {
        String normalized = text(number, "whatsappNumber is required");
        if (!E164.matcher(normalized).matches()) {
            throw new IllegalArgumentException("whatsappNumber must be in E.164 format");
        }
        if (priority < 1 || priority > 1000) {
            throw new IllegalArgumentException("assignmentPriority must be between 1 and 1000");
        }
        if (capacity < 1 || capacity > 20) {
            throw new IllegalArgumentException("maxActiveDeliveries must be between 1 and 20");
        }
        whatsappNumber = normalized;
        vehicleType = Objects.requireNonNull(type, "vehicleType is required");
        vehicleRegistration = optional(registration, 50, "vehicleRegistration");
        this.notes = optional(notes, 1000, "notes");
        autoAssignmentEnabled = autoEnabled;
        assignmentPriority = priority;
        maxActiveDeliveries = capacity;
    }

    private static String text(String value, String message) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(message);
        return value.trim();
    }

    private static String optional(String value, int maximum, String field) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        if (normalized.length() > maximum) throw new IllegalArgumentException(field + " is too long");
        return normalized;
    }

    public UUID getOutletId() { return outletId; }
    public UUID getEmployeeId() { return employeeId; }
    public UUID getUserId() { return userId; }
    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }
    public String getWhatsappNumber() { return whatsappNumber; }
    public CarrierVehicleType getVehicleType() { return vehicleType; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public String getNotes() { return notes; }
    public boolean isAutoAssignmentEnabled() { return autoAssignmentEnabled; }
    public int getAssignmentPriority() { return assignmentPriority; }
    public int getMaxActiveDeliveries() { return maxActiveDeliveries; }
    public Instant getLastAssignedAt() { return lastAssignedAt; }
    public CourierStatus getStatus() { return status; }
    public CourierAvailability getAvailability() { return availability; }
}
