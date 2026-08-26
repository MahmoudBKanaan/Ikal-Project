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

@Entity
@Table(name = "delivery_carrier_assignment_policies")
public class CarrierAssignmentPolicy extends IkalScopedEntity {
    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;
    @Column(name = "auto_assignment_enabled", nullable = false)
    private boolean autoAssignmentEnabled;
    @Enumerated(EnumType.STRING)
    @Column(name = "selection_strategy", nullable = false, length = 40)
    private CarrierAssignmentStrategy selectionStrategy;
    @Column(name = "whatsapp_enabled", nullable = false)
    private boolean whatsappEnabled;
    @Column(name = "message_locale", nullable = false, length = 2)
    private String messageLocale;

    protected CarrierAssignmentPolicy() {}

    public CarrierAssignmentPolicy(UUID companyId, UUID outletId) {
        super(companyId);
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.autoAssignmentEnabled = true;
        this.selectionStrategy = CarrierAssignmentStrategy.LEAST_ACTIVE_THEN_PRIORITY;
        this.whatsappEnabled = true;
        this.messageLocale = "ar";
    }

    public void update(boolean autoAssignmentEnabled,
            CarrierAssignmentStrategy selectionStrategy, boolean whatsappEnabled,
            String messageLocale) {
        this.autoAssignmentEnabled = autoAssignmentEnabled;
        this.selectionStrategy = Objects.requireNonNull(selectionStrategy,
                "selectionStrategy is required");
        String locale = Objects.requireNonNull(messageLocale, "messageLocale is required")
                .trim().toLowerCase(Locale.ROOT);
        if (!locale.equals("ar") && !locale.equals("en")) {
            throw new IllegalArgumentException("messageLocale must be ar or en");
        }
        this.whatsappEnabled = whatsappEnabled;
        this.messageLocale = locale;
    }

    public UUID getOutletId() { return outletId; }
    public boolean isAutoAssignmentEnabled() { return autoAssignmentEnabled; }
    public CarrierAssignmentStrategy getSelectionStrategy() { return selectionStrategy; }
    public boolean isWhatsappEnabled() { return whatsappEnabled; }
    public String getMessageLocale() { return messageLocale; }
}
