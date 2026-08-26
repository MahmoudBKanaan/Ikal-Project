package com.ikal.ops.order.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.order.dto.OrderDeliveryAddressSnapshot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/** Server-owned order aggregate with authoritative totals and guarded lifecycle transitions. */
@Entity
@Table(name = "orders")
public class Order extends IkalScopedEntity {
    @Generated(event = EventType.INSERT)
    @Column(name = "order_number", nullable = false, insertable = false, updatable = false,
            length = 24)
    private String orderNumber;
    @Column(name = "legal_entity_id") private UUID legalEntityId;
    @Column(name = "brand_id", nullable = false, updatable = false) private UUID brandId;
    @Column(name = "outlet_id", nullable = false, updatable = false) private UUID outletId;
    @Column(name = "kitchen_id") private UUID kitchenId;
    @Column(name = "customer_id", updatable = false) private UUID customerId;
    @Column(name = "guest_full_name", updatable = false, length = 255)
    private String guestFullName;
    @Column(name = "guest_phone", updatable = false, length = 50)
    private String guestPhone;
    @Column(name = "normalized_guest_name_search_text", insertable = false, updatable = false)
    private String normalizedGuestNameSearchText;
    @Column(name = "normalized_guest_phone_search_text", insertable = false, updatable = false)
    private String normalizedGuestPhoneSearchText;
    @Column(name = "guest_email", updatable = false, length = 255)
    private String guestEmail;
    @Column(name = "sales_channel_id", nullable = false, updatable = false) private UUID salesChannelId;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_type", nullable = false, updatable = false, length = 40)
    private OrderType orderType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private OrderStatus status;

    @Column(name = "subtotal", nullable = false, precision = 19, scale = 4) private BigDecimal subtotal;
    @Column(name = "discount_total", nullable = false, precision = 19, scale = 4) private BigDecimal discountTotal;
    @Column(name = "delivery_fee", nullable = false, precision = 19, scale = 4) private BigDecimal deliveryFee;
    @Column(name = "tax_total", nullable = false, precision = 19, scale = 4) private BigDecimal taxTotal;
    @Column(name = "grand_total", nullable = false, precision = 19, scale = 4) private BigDecimal grandTotal;
    @Column(name = "currency", nullable = false, updatable = false, length = 3) private String currency;
    @Column(name = "customer_note", length = 1000) private String customerNote;
    @Column(name = "delivery_address_id", updatable = false) private UUID deliveryAddressId;
    @Column(name = "delivery_address_label", updatable = false, length = 100)
    private String deliveryAddressLabel;
    @Column(name = "delivery_city_id", updatable = false) private UUID deliveryCityId;
    @Column(name = "delivery_neighborhood_id", updatable = false) private UUID deliveryNeighborhoodId;
    @Column(name = "delivery_city", updatable = false, length = 120) private String deliveryCity;
    @Column(name = "delivery_district", updatable = false, length = 120)
    private String deliveryDistrict;
    @Column(name = "delivery_city_name_ar", updatable = false, length = 200)
    private String deliveryCityNameAr;
    @Column(name = "delivery_district_name_ar", updatable = false, length = 200)
    private String deliveryDistrictNameAr;
    @Column(name = "delivery_address_line", updatable = false, length = 500)
    private String deliveryAddressLine;
    @Column(name = "delivery_latitude", updatable = false, precision = 9, scale = 6)
    private BigDecimal deliveryLatitude;
    @Column(name = "delivery_longitude", updatable = false, precision = 9, scale = 6)
    private BigDecimal deliveryLongitude;
    @Column(name = "placed_at") private Instant placedAt;
    @Column(name = "preparation_started_at") private Instant preparationStartedAt;
    @Column(name = "preparation_due_at") private Instant preparationDueAt;
    @Column(name = "preparation_duration_minutes") private Integer preparationDurationMinutes;

    protected Order() { }

    public Order(UUID ikalCompanyId, UUID legalEntityId, UUID brandId, UUID outletId,
            UUID kitchenId, UUID customerId, UUID salesChannelId, OrderType orderType,
            BigDecimal subtotal, BigDecimal discountTotal, BigDecimal deliveryFee,
            BigDecimal taxTotal, BigDecimal grandTotal, String currency, String customerNote) {
        super(ikalCompanyId);
        this.legalEntityId = legalEntityId;
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.outletId = outletId;
        this.kitchenId = kitchenId;
        this.customerId = customerId;
        this.salesChannelId = Objects.requireNonNull(salesChannelId, "salesChannelId is required");
        this.orderType = Objects.requireNonNull(orderType, "orderType is required");
        this.currency = requireCurrency(currency);
        this.customerNote = requireNote(customerNote);
        setTotals(subtotal, discountTotal, deliveryFee, taxTotal, grandTotal);
        this.status = OrderStatus.DRAFT;
    }

    /** Internal pricing operation; application services and kitchen users cannot invoke it. */
    void reprice(BigDecimal subtotal, BigDecimal discountTotal, BigDecimal deliveryFee,
            BigDecimal taxTotal, BigDecimal grandTotal) {
        requireStatus(OrderStatus.DRAFT);
        setTotals(subtotal, discountTotal, deliveryFee, taxTotal, grandTotal);
    }

    public void assignKitchen(UUID kitchenId) {
        if (status != OrderStatus.DRAFT && status != OrderStatus.PLACED
                && status != OrderStatus.ACCEPTED) {
            throw new IllegalStateException("kitchen cannot be assigned from " + status);
        }
        this.kitchenId = Objects.requireNonNull(kitchenId, "kitchenId is required");
    }

    public void attachGuestCustomerData(GuestOrderCustomerData data) {
        if (customerId != null) {
            throw new IllegalStateException("account order cannot contain guest customer data");
        }
        if (guestFullName != null || guestPhone != null || guestEmail != null) {
            throw new IllegalStateException("guest customer data is already attached");
        }
        GuestOrderCustomerData required = Objects.requireNonNull(
                data, "guestCustomerData is required");
        guestFullName = required.fullName();
        guestPhone = required.phone();
        guestEmail = required.email();
    }

    public void attachDeliveryAddress(OrderDeliveryAddressSnapshot address) {
        requireStatus(OrderStatus.DRAFT);
        if (orderType != OrderType.DELIVERY) {
            throw new IllegalStateException("delivery address is allowed only for delivery orders");
        }
        if (deliveryAddressId != null) {
            throw new IllegalStateException("delivery address is already attached");
        }
        OrderDeliveryAddressSnapshot required = Objects.requireNonNull(
                address, "deliveryAddress is required");
        deliveryAddressId = required.addressId();
        deliveryAddressLabel = required.label();
        deliveryCityId = required.cityId();
        deliveryNeighborhoodId = required.neighborhoodId();
        deliveryCity = required.city();
        deliveryDistrict = required.district();
        deliveryCityNameAr = required.cityNameAr();
        deliveryDistrictNameAr = required.districtNameAr();
        deliveryAddressLine = required.addressLine();
        deliveryLatitude = required.latitude();
        deliveryLongitude = required.longitude();
    }

    public void place(Instant placedAt) {
        requireStatus(OrderStatus.DRAFT);
        this.placedAt = Objects.requireNonNull(placedAt, "placedAt is required");
        status = OrderStatus.PLACED;
    }

    public void accept() { transition(OrderStatus.PLACED, OrderStatus.ACCEPTED); }
    public void sendToKitchen() {
        requireStatus(OrderStatus.ACCEPTED);
        status = OrderStatus.SENT_TO_KITCHEN;
    }
    /**
     * Legacy zero-duration transition retained for callers that do not own the
     * preparation schedule. Operational starts must use the timed overload.
     */
    public void markPreparing() { markPreparing(Instant.EPOCH, 0); }
    public void markPreparing(Instant startedAt, int durationMinutes) {
        if (durationMinutes < 0) throw new IllegalArgumentException("preparation duration is invalid");
        transition(OrderStatus.SENT_TO_KITCHEN, OrderStatus.PREPARING);
        preparationStartedAt = Objects.requireNonNull(startedAt, "preparation start is required");
        preparationDurationMinutes = durationMinutes;
        preparationDueAt = startedAt.plusSeconds(Math.multiplyExact(durationMinutes, 60L));
    }
    public void markReady() { transition(OrderStatus.PREPARING, OrderStatus.READY); }
    public void markOutForDelivery() {
        requireStatus(OrderStatus.READY);
        if (orderType != OrderType.DELIVERY && orderType != OrderType.PLATFORM_DELIVERY) {
            throw new IllegalStateException("order type does not support delivery dispatch");
        }
        status = OrderStatus.OUT_FOR_DELIVERY;
    }
    public void complete() {
        if (status != OrderStatus.READY && status != OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("order cannot complete from " + status);
        }
        if ((orderType == OrderType.DELIVERY || orderType == OrderType.PLATFORM_DELIVERY)
                && status != OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("delivery order must be out for delivery");
        }
        status = OrderStatus.COMPLETED;
    }
    public void cancel() {
        if (status != OrderStatus.DRAFT && status != OrderStatus.PLACED
                && status != OrderStatus.ACCEPTED) {
            throw new IllegalStateException("order cannot cancel from " + status);
        }
        status = OrderStatus.CANCELLED;
    }
    public void requestRefund() { transition(OrderStatus.COMPLETED, OrderStatus.REFUND_REQUESTED); }
    public void markRefunded() { transition(OrderStatus.REFUND_REQUESTED, OrderStatus.REFUNDED); }
    public void rejectRefundRequest() { transition(OrderStatus.REFUND_REQUESTED, OrderStatus.COMPLETED); }

    public boolean belongsToBrand(UUID brandId) { return this.brandId.equals(brandId); }
    public boolean belongsToOutlet(UUID outletId) {
        return this.outletId != null && this.outletId.equals(outletId);
    }
    public boolean belongsToKitchen(UUID kitchenId) {
        return this.kitchenId != null && this.kitchenId.equals(kitchenId);
    }
    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId != null && this.customerId.equals(customerId);
    }
    public boolean isGuestOrder() { return customerId == null; }
    public boolean belongsToSalesChannel(UUID salesChannelId) {
        return this.salesChannelId.equals(salesChannelId);
    }
    public UUID getLegalEntityId() { return legalEntityId; }
    public String getOrderNumber() { return orderNumber; }
    public UUID getBrandId() { return brandId; }
    public UUID getOutletId() { return outletId; }
    public UUID getKitchenId() { return kitchenId; }
    public UUID getCustomerId() { return customerId; }
    public String getGuestFullName() { return guestFullName; }
    public String getGuestPhone() { return guestPhone; }
    public String getGuestEmail() { return guestEmail; }
    public UUID getSalesChannelId() { return salesChannelId; }
    public OrderType getOrderType() { return orderType; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDiscountTotal() { return discountTotal; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getTaxTotal() { return taxTotal; }
    public BigDecimal getGrandTotal() { return grandTotal; }
    public String getCurrency() { return currency; }
    public String getCustomerNote() { return customerNote; }
    public UUID getDeliveryAddressId() { return deliveryAddressId; }
    public String getDeliveryAddressLabel() { return deliveryAddressLabel; }
    public UUID getDeliveryCityId() { return deliveryCityId; }
    public UUID getDeliveryNeighborhoodId() { return deliveryNeighborhoodId; }
    public String getDeliveryCity() { return deliveryCity; }
    public String getDeliveryDistrict() { return deliveryDistrict; }
    public String getDeliveryCityNameAr() { return deliveryCityNameAr; }
    public String getDeliveryDistrictNameAr() { return deliveryDistrictNameAr; }
    public String getDeliveryAddressLine() { return deliveryAddressLine; }
    public BigDecimal getDeliveryLatitude() { return deliveryLatitude; }
    public BigDecimal getDeliveryLongitude() { return deliveryLongitude; }
    public Instant getPlacedAt() { return placedAt; }
    public Instant getPreparationStartedAt() { return preparationStartedAt; }
    public Instant getPreparationDueAt() { return preparationDueAt; }
    public Integer getPreparationDurationMinutes() { return preparationDurationMinutes; }
    public boolean isPreparationComplete(Instant now) {
        return preparationDueAt != null && !preparationDueAt.isAfter(now);
    }

    private void transition(OrderStatus from, OrderStatus to) { requireStatus(from); status = to; }
    private void requireStatus(OrderStatus required) {
        if (status != required) throw new IllegalStateException("order must be " + required + " but was " + status);
    }
    private void setTotals(BigDecimal subtotal, BigDecimal discount, BigDecimal delivery,
            BigDecimal tax, BigDecimal grand) {
        BigDecimal validSubtotal = money(subtotal, "subtotal");
        BigDecimal validDiscount = money(discount, "discountTotal");
        BigDecimal validDelivery = money(delivery, "deliveryFee");
        BigDecimal validTax = money(tax, "taxTotal");
        BigDecimal validGrand = money(grand, "grandTotal");
        if (validDiscount.compareTo(validSubtotal) > 0) {
            throw new IllegalArgumentException("discountTotal exceeds subtotal");
        }
        BigDecimal calculated = validSubtotal.subtract(validDiscount).add(validDelivery).add(validTax);
        if (calculated.compareTo(validGrand) != 0) {
            throw new IllegalArgumentException("grandTotal is inconsistent");
        }
        this.subtotal=validSubtotal; this.discountTotal=validDiscount; this.deliveryFee=validDelivery;
        this.taxTotal=validTax; this.grandTotal=validGrand;
    }
    private static BigDecimal money(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.scale() > 4 || value.precision() > 19) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }
    private static String requireCurrency(String value) {
        if (value == null) throw new IllegalArgumentException("currency is required");
        String normalized=value.trim().toUpperCase(Locale.ROOT);
        try { Currency.getInstance(normalized); } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("currency is invalid");
        }
        return normalized;
    }
    private static String requireNote(String value) {
        if (value == null || value.isBlank()) return null;
        if (value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException("customerNote is invalid");
        }
        if (value.codePointCount(0,value.length())>1000) {
            throw new IllegalArgumentException("customerNote is invalid");
        }
        return value;
    }
}
