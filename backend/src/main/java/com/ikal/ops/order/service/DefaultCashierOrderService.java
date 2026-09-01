package com.ikal.ops.order.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.kitchen.service.CustomerThermalBillService;
import com.ikal.ops.order.domain.GuestOrderCustomerData;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.domain.ManagementOrderCommandReceipt;
import com.ikal.ops.order.dto.CashierOrderResponse;
import com.ikal.ops.order.dto.CreateCashierOrderRequest;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.repository.ManagementOrderCommandReceiptRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultCashierOrderService implements CashierOrderService {
    private static final String MANAGE = "orders.order.manage";
    private static final String IN_BRANCH = "IN_BRANCH";

    private final OutletRepository outlets;
    private final SalesChannelRepository salesChannels;
    private final OrderCreationService orderCreation;
    private final CustomerOrderPricingContextFactory pricingContexts;
    private final OrderIssuingLegalEntityResolver legalEntities;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ManagementOrderCommandReceiptRepository receipts;
    private final PermissionService permissions;
    private final AuditService audit;
    private final CustomerThermalBillService thermalBills;
    private final Clock clock;

    public DefaultCashierOrderService(
            OutletRepository outlets,
            SalesChannelRepository salesChannels,
            OrderCreationService orderCreation,
            CustomerOrderPricingContextFactory pricingContexts,
            OrderIssuingLegalEntityResolver legalEntities,
            OrderRepository orders,
            PaymentRepository payments,
            ManagementOrderCommandReceiptRepository receipts,
            PermissionService permissions,
            AuditService audit,
            CustomerThermalBillService thermalBills,
            Clock clock) {
        this.outlets = Objects.requireNonNull(outlets);
        this.salesChannels = Objects.requireNonNull(salesChannels);
        this.orderCreation = Objects.requireNonNull(orderCreation);
        this.pricingContexts = Objects.requireNonNull(pricingContexts);
        this.legalEntities = Objects.requireNonNull(legalEntities);
        this.orders = Objects.requireNonNull(orders);
        this.payments = Objects.requireNonNull(payments);
        this.receipts = Objects.requireNonNull(receipts);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.thermalBills = Objects.requireNonNull(thermalBills);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    @Transactional
    public CashierOrderResponse create(
            CreateCashierOrderRequest request, String idempotencyKey, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(user, "user is required");
        String key = safeKey(idempotencyKey);
        permissions.require(user, MANAGE, RequiredScope.outlet(request.outletId()));
        requireOutlet(request, user);
        requireOrderType(request.orderType());
        requirePaymentMethod(request.paymentMethod());
        String fingerprint = fingerprint(request);
        var prior = receipts.findByCompanyIdAndKey(user.ikalCompanyId(), key);
        if (prior.isPresent()) {
            if (!prior.get().getFingerprint().equals(fingerprint)) {
                throw new IllegalStateException(
                        "Idempotency-Key was reused with a different order command");
            }
            Order replayed = orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                            prior.get().getOrderId(), user.ikalCompanyId())
                    .orElseThrow(() -> new IllegalStateException("Created order is unavailable"));
            Payment payment = payments
                    .findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                            replayed.getId(), user.ikalCompanyId())
                    .orElse(null);
            return response(replayed, payment, thermalBills.create(replayed, payment));
        }

        var channel = salesChannels.findByCodeAndDeletedAtIsNull(IN_BRANCH)
                .filter(value -> value.getStatus() == SalesChannelStatus.ACTIVE)
                .orElseThrow(() -> new IllegalStateException("In-branch sales channel is unavailable"));
        List<CreateOrderItemCommand> items = request.items().stream()
                .map(item -> new CreateOrderItemCommand(
                        item.menuItemId(), item.quantity(), item.modifierIds(),
                        item.specificationOptionIds()))
                .toList();
        CreateOrderCommand command = new CreateOrderCommand(
                request.brandId(), request.outletId(), channel.getId(), null,
                "CASHIER-" + key, request.orderType(), normalized(request.customerNote()), items);
        var pricing = pricingContexts.create(command, user);
        var guest = guestData(request);
        var legalEntityId = legalEntities.resolve(
                user.ikalCompanyId(), request.brandId(), request.outletId());
        Order order = orderCreation.create(new CreatePricedOrderRequest(
                pricing, legalEntityId, null, null, guest, null));
        Payment payment = null;
        if (order.getGrandTotal().signum() > 0) {
            payment = new Payment(
                    user.ikalCompanyId(), order.getId(), request.paymentMethod(),
                    order.getGrandTotal(), order.getCurrency(), null, null, null);
            payment.markCreated(user.userId());
            payment = payments.saveAndFlush(payment);
        }
        order.place(clock.instant());
        order.markUpdated(user.userId());
        order = orders.saveAndFlush(order);
        receipts.saveAndFlush(new ManagementOrderCommandReceipt(
                user.ikalCompanyId(), key, fingerprint, order.getId(), clock.instant()));
        audit.record(AuditCommand.of(
                user.ikalCompanyId(), legalEntityId, request.brandId(), user.userId(),
                "cashier.order.created", "ORDER", order.getId()));
        return response(order, payment, thermalBills.create(order, payment));
    }

    private void requireOutlet(CreateCashierOrderRequest request, CurrentUser user) {
        outlets.findAccessibleById(request.outletId())
                .filter(outlet -> outlet.belongsToIkalCompany(user.ikalCompanyId()))
                .filter(outlet -> outlet.belongsToBrand(request.brandId()))
                .filter(outlet -> outlet.getStatus() == OutletStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Outlet not found"));
    }

    private static GuestOrderCustomerData guestData(CreateCashierOrderRequest request) {
        boolean hasName = StringUtils.hasText(request.customerName());
        boolean hasPhone = StringUtils.hasText(request.customerPhone());
        boolean hasEmail = StringUtils.hasText(request.customerEmail());
        if (!hasName && !hasPhone && !hasEmail) return null;
        if (!hasName || !hasPhone) {
            throw new IllegalArgumentException(
                    "Customer name and phone are both required when contact details are provided");
        }
        return new GuestOrderCustomerData(
                request.customerName(), request.customerPhone(), request.customerEmail());
    }

    private static void requireOrderType(OrderType type) {
        if (type != OrderType.DINE_IN && type != OrderType.PICKUP
                && type != OrderType.DRIVE_THROUGH) {
            throw new IllegalArgumentException("orderType is unavailable for cashier orders");
        }
    }

    static void requirePaymentMethod(PaymentMethod method) {
        if (method != PaymentMethod.CASH && method != PaymentMethod.MADA) {
            throw new IllegalArgumentException("paymentMethod is unavailable for cashier orders");
        }
    }

    private static CashierOrderResponse response(Order order, Payment payment,
            com.ikal.ops.kitchen.dto.ThermalBillPrintResult billPrint) {
        var paymentResponse = payment == null ? null : new CashierOrderResponse.PaymentSummary(
                payment.getId(), payment.getMethod(), payment.getStatus(),
                payment.getAmount().toPlainString(), payment.getCurrency());
        return new CashierOrderResponse(
                order.getId(), order.getOrderNumber(), order.getStatus(), order.getBrandId(),
                order.getOutletId(), order.getSubtotal().toPlainString(),
                order.getDiscountTotal().toPlainString(), order.getTaxTotal().toPlainString(),
                order.getGrandTotal().toPlainString(), order.getCurrency(), paymentResponse,
                new CashierOrderResponse.BillPrintSummary(
                        billPrint.jobId(), billPrint.status(), billPrint.printerName()));
    }

    private static String safeKey(String key) {
        if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}")) {
            throw new IllegalArgumentException(
                    "Idempotency-Key is required and must be 8-128 safe characters");
        }
        return key.trim();
    }

    private static String fingerprint(Object value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(Objects.toString(value).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String normalized(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
