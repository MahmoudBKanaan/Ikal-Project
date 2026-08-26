package com.ikal.ops.accounting.service;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.domain.CustomerInvoiceIdempotencyKey;
import com.ikal.ops.accounting.domain.CustomerInvoiceLine;
import com.ikal.ops.accounting.domain.InvoiceProblemCode;
import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.accounting.domain.InvoiceTaxSubtotal;
import com.ikal.ops.accounting.domain.InvoiceType;
import com.ikal.ops.accounting.dto.CustomerReceiptLineResponse;
import com.ikal.ops.accounting.dto.CustomerReceiptResponse;
import com.ikal.ops.accounting.dto.CustomerReceiptTaxSubtotalResponse;
import com.ikal.ops.accounting.pdf.SimplifiedTaxInvoicePdfRenderer;
import com.ikal.ops.accounting.repository.CustomerInvoiceIdempotencyKeyRepository;
import com.ikal.ops.accounting.repository.CustomerInvoiceLineRepository;
import com.ikal.ops.accounting.repository.CustomerInvoiceRepository;
import com.ikal.ops.accounting.repository.InvoiceTaxSubtotalRepository;
import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.legalentity.service.LegalEntityInvoiceReadinessValidator;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.vat.domain.TaxCode;
import com.ikal.ops.vat.repository.TaxCodeRepository;
import com.ikal.ops.zatca.domain.ZatcaProfile;
import com.ikal.ops.zatca.qr.ZatcaTlvQr;
import com.ikal.ops.zatca.repository.ZatcaProfileRepository;
import com.ikal.ops.zatca.signing.InvoiceSignature;
import com.ikal.ops.zatca.signing.InvoiceSigner;
import com.ikal.ops.zatca.signing.SimulatorInvoiceSigner;
import com.ikal.ops.zatca.xml.UblInvoiceDocument;
import com.ikal.ops.zatca.xml.UblInvoiceValidator;
import com.ikal.ops.zatca.xml.UblInvoiceWriter;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.Document;

@Service
public class CustomerReceiptService {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");

    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final CustomerRepository customers;
    private final PaymentRepository payments;
    private final LegalEntityRepository legalEntities;
    private final BrandRepository brands;
    private final OutletRepository outlets;
    private final TaxCodeRepository taxCodes;
    private final ZatcaProfileRepository zatcaProfiles;
    private final CustomerInvoiceRepository invoices;
    private final CustomerInvoiceLineRepository invoiceLines;
    private final InvoiceTaxSubtotalRepository taxSubtotals;
    private final CustomerInvoiceIdempotencyKeyRepository idempotencyKeys;
    private final InvoiceNumberService numbers;
    private final InvoiceCalculationEngine calculator;
    private final LegalEntityInvoiceReadinessValidator readiness;
    private final InvoiceArtifactStore artifacts;
    private final InvoiceSigner signer;
    private final SimplifiedTaxInvoicePdfRenderer pdfs;
    private final AuditService audit;
    private final OutboxEventRepository outbox;
    private final Clock clock;

    @Autowired
    public CustomerReceiptService(
            OrderRepository orders,
            OrderItemRepository orderItems,
            CustomerRepository customers,
            PaymentRepository payments,
            LegalEntityRepository legalEntities,
            BrandRepository brands,
            OutletRepository outlets,
            TaxCodeRepository taxCodes,
            ZatcaProfileRepository zatcaProfiles,
            CustomerInvoiceRepository invoices,
            CustomerInvoiceLineRepository invoiceLines,
            InvoiceTaxSubtotalRepository taxSubtotals,
            CustomerInvoiceIdempotencyKeyRepository idempotencyKeys,
            InvoiceNumberService numbers,
            InvoiceCalculationEngine calculator,
            LegalEntityInvoiceReadinessValidator readiness,
            InvoiceArtifactStore artifacts,
            InvoiceSigner signer,
            AuditService audit,
            OutboxEventRepository outbox) {
        this(orders, orderItems, customers, payments, legalEntities, brands, outlets, taxCodes,
                zatcaProfiles, invoices, invoiceLines, taxSubtotals, idempotencyKeys, numbers,
                calculator, readiness, artifacts, signer, audit, outbox, Clock.systemUTC());
    }

    CustomerReceiptService(
            OrderRepository orders,
            OrderItemRepository orderItems,
            CustomerRepository customers,
            PaymentRepository payments,
            LegalEntityRepository legalEntities,
            BrandRepository brands,
            OutletRepository outlets,
            TaxCodeRepository taxCodes,
            ZatcaProfileRepository zatcaProfiles,
            CustomerInvoiceRepository invoices,
            CustomerInvoiceLineRepository invoiceLines,
            InvoiceTaxSubtotalRepository taxSubtotals,
            CustomerInvoiceIdempotencyKeyRepository idempotencyKeys,
            InvoiceNumberService numbers,
            InvoiceCalculationEngine calculator,
            LegalEntityInvoiceReadinessValidator readiness,
            InvoiceArtifactStore artifacts,
            InvoiceSigner signer,
            AuditService audit,
            OutboxEventRepository outbox,
            Clock clock) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.customers = customers;
        this.payments = payments;
        this.legalEntities = legalEntities;
        this.brands = brands;
        this.outlets = outlets;
        this.taxCodes = taxCodes;
        this.zatcaProfiles = zatcaProfiles;
        this.invoices = invoices;
        this.invoiceLines = invoiceLines;
        this.taxSubtotals = taxSubtotals;
        this.idempotencyKeys = idempotencyKeys;
        this.numbers = numbers;
        this.calculator = calculator;
        this.readiness = readiness;
        this.artifacts = artifacts;
        this.signer = signer;
        this.pdfs = new SimplifiedTaxInvoicePdfRenderer();
        this.audit = audit;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional
    public CustomerReceiptResponse ensure(UUID orderId, String idempotencyKey, CurrentUser user) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvoiceProblemException(InvoiceProblemCode.IDEMPOTENCY_KEY_REQUIRED);
        }
        Customer customer = requireCustomer(user);
        Order order = requireOwnedOrder(orderId, customer, user);
        var existingKey = idempotencyKeys.findByIkalCompanyIdAndActorUserIdAndIdempotencyKey(
                user.ikalCompanyId(), user.userId(), idempotencyKey.trim());
        if (existingKey.isPresent()) {
            if (!existingKey.get().getOrderId().equals(order.getId())) {
                throw new InvoiceProblemException(InvoiceProblemCode.IDEMPOTENCY_CONFLICT);
            }
            return toResponse(loadInvoice(existingKey.get().getInvoiceId()));
        }
        CustomerInvoice existing = invoices.findByOrderIdAndInvoiceTypeAndDeletedAtIsNull(
                order.getId(), InvoiceType.SIMPLIFIED_TAX_INVOICE).orElse(null);
        if (existing != null) {
            remember(user, idempotencyKey.trim(), order.getId(), existing.getId());
            return toResponse(existing);
        }
        requireEligible(order, user);
        try {
            CustomerInvoice issued = issue(order, customer, user);
            remember(user, idempotencyKey.trim(), order.getId(), issued.getId());
            return toResponse(issued);
        } catch (DataIntegrityViolationException duplicate) {
            CustomerInvoice raced = invoices.findByOrderIdAndInvoiceTypeAndDeletedAtIsNull(
                    order.getId(), InvoiceType.SIMPLIFIED_TAX_INVOICE)
                    .orElseThrow(() -> duplicate);
            remember(user, idempotencyKey.trim(), order.getId(), raced.getId());
            return toResponse(raced);
        }
    }

    @Transactional(readOnly = true)
    public CustomerReceiptResponse get(UUID orderId, CurrentUser user) {
        Customer customer = requireCustomer(user);
        Order order = requireOwnedOrder(orderId, customer, user);
        CustomerInvoice invoice = invoices.findByOrderIdAndInvoiceTypeAndDeletedAtIsNull(
                order.getId(), InvoiceType.SIMPLIFIED_TAX_INVOICE)
                .orElseThrow(() -> new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_FOUND));
        return toResponse(invoice);
    }

    @Transactional
    public byte[] pdf(UUID orderId, CurrentUser user) {
        return pdf(orderId, user, Locale.ENGLISH);
    }

    @Transactional
    public byte[] pdf(UUID orderId, CurrentUser user, Locale locale) {
        CustomerInvoice invoice = requireIssued(orderId, user);
        byte[] content = renderLocalizedPdf(invoice, locale);
        audit.record(AuditCommand.of(
                invoice.getIkalCompanyId(), invoice.getLegalEntityId(), invoice.getBrandId(),
                user.userId(), "customer-invoice.downloaded", "CUSTOMER_INVOICE", invoice.getId()));
        return content;
    }

    @Transactional
    public byte[] xml(UUID orderId, CurrentUser user) {
        CustomerInvoice invoice = requireIssued(orderId, user);
        return loadOrRegenerateXml(invoice);
    }

    public CustomerReceiptResponse toResponse(CustomerInvoice invoice) {
        List<CustomerInvoiceLine> lines = invoiceLines
                .findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId());
        List<InvoiceTaxSubtotal> groups = taxSubtotals
                .findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(invoice.getId());
        return new CustomerReceiptResponse(
                invoice.getId(), invoice.getOrderId(), invoice.getInvoiceNumber(),
                invoice.getInvoiceUuid(), invoice.getInvoiceType().name(), invoice.getStatus().name(),
                invoice.getIssuedAt(), invoice.getCurrency(), invoice.getTaxExclusiveTotal(),
                invoice.getOrderDiscountTotal(), invoice.getDeliveryCharge(), invoice.getTaxTotal(),
                invoice.getTaxInclusiveTotal(), invoice.getPayableAmount(), invoice.getPaymentMethod(),
                invoice.getOrderNumberSnapshot(), invoice.getSupplierLegalNameAr(),
                invoice.getSupplierLegalNameEn(), invoice.getSupplierVatNumber(), invoice.isSimulation(),
                "فاتورة ضريبية مبسطة", "Simplified Tax Invoice",
                lines.stream().map(line -> new CustomerReceiptLineResponse(
                        line.getId(), line.getLineNumber(), line.getItemNameAr(), line.getItemNameEn(),
                        line.getQuantity(), line.getUnit(), line.getUnitPriceExclusive(),
                        line.getLineDiscount(), line.getTaxableAmount(), line.getVatCategory(),
                        line.getVatRate(), line.getVatAmount(), line.getTotalInclusive())).toList(),
                groups.stream().map(group -> new CustomerReceiptTaxSubtotalResponse(
                        group.getVatCategory(), group.getVatRate(), group.getTaxableAmount(),
                        group.getTaxAmount())).toList());
    }

    private CustomerInvoice issue(Order order, Customer customer, CurrentUser user) {
        if (order.getLegalEntityId() == null) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
        }
        LegalEntity legalEntity = legalEntities.findAccessibleById(order.getLegalEntityId())
                .orElseThrow(() -> new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_MISSING));
        ZatcaProfile profile = zatcaProfiles.findByLegalEntityIdAndDeletedAtIsNull(legalEntity.getId())
                .orElse(null);
        readiness.requireReady(legalEntity, profile, false);
        List<OrderItem> items = orderItems.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(order.getId());
        TaxCode taxCode = taxCodes.findActiveOn(legalEntity.getId(), LocalDate.now(RIYADH))
                .stream().findFirst().orElse(null);
        InvoiceCalculation calculation = calculator.calculate(order, items, taxCode);
        Instant issuedAt = clock.instant();
        boolean simulation = profile == null || profile.isSimulation() || !profile.isProductionApproved();
        var number = numbers.next(legalEntity.getId(), InvoiceType.SIMPLIFIED_TAX_INVOICE, simulation,
                issuedAt.atZone(RIYADH));
        Payment payment = payments.findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                order.getId(), order.getIkalCompanyId()).orElse(null);
        CustomerInvoice invoice = new CustomerInvoice(
                order.getIkalCompanyId(), legalEntity.getId(), order.getBrandId(), order.getOutletId(),
                order.getId(), order.getCustomerId(), number.invoiceNumber(), UUID.randomUUID(),
                InvoiceType.SIMPLIFIED_TAX_INVOICE, issuedAt, order.getPlacedAt(), order.getCurrency(),
                calculation.taxExclusiveTotal(), calculation.lineDiscountTotal(),
                calculation.orderDiscountTotal(), calculation.deliveryCharge(), calculation.taxTotal(),
                calculation.taxInclusiveTotal(), calculation.prepaidAmount(), calculation.payableAmount(),
                payment == null ? null : payment.getMethod().name(), order.getOrderNumber());
        invoice.assignSupplierSnapshot(
                legalEntity.getLegalNameAr(), legalEntity.getLegalNameEn(),
                legalEntity.getVatRegistrationNumber(), legalEntity.getCommercialRegistrationNumber(),
                legalEntity.getCommercialRegistrationScheme() == null ? "CRN"
                        : legalEntity.getCommercialRegistrationScheme(),
                legalEntity.getStreet(), legalEntity.getBuildingNumber(),
                legalEntity.getAdditionalNumber(), legalEntity.getDistrict(), legalEntity.getCity(),
                legalEntity.getProvince(), legalEntity.getPostalCode(), legalEntity.getCountryCode(),
                legalEntity.getBranchIdentifier());
        invoice.assignCustomerSnapshot(customer.getFullName(), null);
        if (profile != null) {
            invoice.assignZatcaProfile(profile.getId(), profile.getEnvironment(), simulation);
        }
        invoice.markCreated(user.userId());
        CustomerInvoice saved = invoices.saveAndFlush(invoice);

        int lineNumber = 1;
        for (InvoiceCalculation.Line line : calculation.lines()) {
            CustomerInvoiceLine persisted = new CustomerInvoiceLine(
                    saved.getId(), line.orderItemId(), lineNumber++, line.nameAr(), line.nameEn(),
                    line.quantity(), line.unit(), line.unitPriceExclusive(), line.grossAmount(),
                    line.lineDiscount(), line.taxableAmount(), line.vatCategory(), line.vatRate(),
                    line.vatAmount(), line.totalInclusive(), line.roundingAdjustment());
            persisted.markCreated(user.userId());
            invoiceLines.save(persisted);
        }
        for (InvoiceCalculation.TaxGroup group : calculation.taxGroups()) {
            InvoiceTaxSubtotal persisted = new InvoiceTaxSubtotal(
                    saved.getId(), group.vatCategory(), group.vatRate(), group.taxableAmount(),
                    group.taxAmount(), group.exemptionReasonCode(), group.exemptionReason());
            persisted.markCreated(user.userId());
            taxSubtotals.save(persisted);
        }

        Brand brand = brands.findAccessibleById(order.getBrandId()).orElse(null);
        Outlet outlet = order.getOutletId() == null
                ? null : outlets.findAccessibleById(order.getOutletId()).orElse(null);
        generateArtifacts(saved, brand, outlet, user.userId());
        audit.record(AuditCommand.of(
                saved.getIkalCompanyId(), saved.getLegalEntityId(), saved.getBrandId(),
                user.userId(), "customer-invoice.issued", "CUSTOMER_INVOICE", saved.getId()));
        outbox.save(new OutboxEvent("CustomerInvoice", saved.getId(), "customer-invoice.issued",
                "{\"invoiceId\":\"" + saved.getId() + "\",\"orderId\":\"" + order.getId() + "\"}"));
        return saved;
    }

    private void generateArtifacts(CustomerInvoice invoice, Brand brand, Outlet outlet, UUID actorId) {
        List<CustomerInvoiceLine> lines = invoiceLines
                .findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId());
        List<InvoiceTaxSubtotal> groups = taxSubtotals
                .findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(invoice.getId());
        Document ubl = UblInvoiceDocument.build(invoice, lines, groups, brand, outlet, null);
        byte[] xml = UblInvoiceWriter.write(ubl);
        InvoiceSignature signature = signer.sign(xml);
        Map<Integer, String> tags = new LinkedHashMap<>();
        tags.put(ZatcaTlvQr.SELLER_NAME, invoice.getSupplierLegalNameAr());
        tags.put(ZatcaTlvQr.VAT_NUMBER, invoice.getSupplierVatNumber());
        tags.put(ZatcaTlvQr.TIMESTAMP, invoice.getIssuedAt().toString());
        tags.put(ZatcaTlvQr.TOTAL_WITH_VAT, invoice.getTaxInclusiveTotal().toPlainString());
        tags.put(ZatcaTlvQr.VAT_TOTAL, invoice.getTaxTotal().toPlainString());
        tags.put(ZatcaTlvQr.XML_HASH, signature.xmlSha256Hex());
        tags.put(ZatcaTlvQr.ECDSA_SIGNATURE, signature.ecdsaSignatureBase64());
        tags.put(ZatcaTlvQr.ECDSA_PUBLIC_KEY, signature.ecdsaPublicKeyBase64());
        invoice.assignSecurity(signature.xmlSha256Hex(), null, ZatcaTlvQr.encode(tags),
                invoice.getInvoiceCounterValue(), invoice.getPreviousInvoiceHash());
        ubl = UblInvoiceDocument.build(invoice, lines, groups, brand, outlet, signature);
        UblInvoiceValidator.ValidationResult validation = UblInvoiceValidator.validate(ubl);
        if (!validation.valid()) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
        }
        xml = UblInvoiceWriter.write(ubl);
        byte[] pdf = pdfs.render(invoice, lines, brand, outlet);
        invoice.assignSecurity(
                SimulatorInvoiceSigner.sha256Hex(xml),
                SimulatorInvoiceSigner.sha256Hex(pdf),
                invoice.getQrPayload(),
                invoice.getInvoiceCounterValue(),
                invoice.getPreviousInvoiceHash());
        var xmlAsset = artifacts.store(invoice.getIkalCompanyId(), invoice.getLegalEntityId(),
                invoice.getBrandId(), actorId, FilePurpose.CUSTOMER_INVOICE_XML,
                "simplified-tax-invoice.xml", MediaType.APPLICATION_XML_VALUE, xml);
        var pdfAsset = artifacts.store(invoice.getIkalCompanyId(), invoice.getLegalEntityId(),
                invoice.getBrandId(), actorId, FilePurpose.CUSTOMER_INVOICE_PDF,
                "simplified-tax-invoice.pdf", MediaType.APPLICATION_PDF_VALUE, pdf);
        invoice.assignArtifacts(pdfAsset.getId(), xmlAsset.getId());
        invoices.save(invoice);
        audit.record(AuditCommand.of(
                invoice.getIkalCompanyId(), invoice.getLegalEntityId(), invoice.getBrandId(),
                actorId, "customer-invoice.artifacts-generated", "CUSTOMER_INVOICE", invoice.getId()));
    }

    private byte[] renderLocalizedPdf(CustomerInvoice invoice, Locale locale) {
        Brand brand = brands.findAccessibleById(invoice.getBrandId()).orElse(null);
        Outlet outlet = invoice.getOutletId() == null
                ? null : outlets.findAccessibleById(invoice.getOutletId()).orElse(null);
        List<CustomerInvoiceLine> lines = invoiceLines
                .findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId());
        return pdfs.render(invoice, lines, brand, outlet, locale);
    }

    private byte[] loadOrRegenerateXml(CustomerInvoice invoice) {
        if (invoice.getXmlFileAssetId() != null) {
            try {
                return artifacts.read(invoice.getXmlFileAssetId());
            } catch (RuntimeException ignored) {
                // regenerate from the immutable snapshot
            }
        }
        Brand brand = brands.findAccessibleById(invoice.getBrandId()).orElse(null);
        Outlet outlet = invoice.getOutletId() == null
                ? null : outlets.findAccessibleById(invoice.getOutletId()).orElse(null);
        return UblInvoiceWriter.write(UblInvoiceDocument.build(
                invoice,
                invoiceLines.findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId()),
                taxSubtotals.findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(invoice.getId()),
                brand, outlet, null));
    }

    private CustomerInvoice requireIssued(UUID orderId, CurrentUser user) {
        Customer customer = requireCustomer(user);
        Order order = requireOwnedOrder(orderId, customer, user);
        return invoices.findByOrderIdAndInvoiceTypeAndDeletedAtIsNull(
                order.getId(), InvoiceType.SIMPLIFIED_TAX_INVOICE)
                .orElseThrow(() -> new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_FOUND));
    }

    private void requireEligible(Order order, CurrentUser user) {
        if (order.getStatus() == OrderStatus.DRAFT || order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_ELIGIBLE);
        }
        Payment payment = payments.findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                order.getId(), user.ikalCompanyId()).orElse(null);
        if (order.getGrandTotal().signum() == 0) {
            return;
        }
        if (payment == null) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_ELIGIBLE);
        }
        if (payment.getMethod() == PaymentMethod.CASH) {
            if (payment.getStatus() == PaymentStatus.FAILED
                    || payment.getStatus() == PaymentStatus.CANCELLED) {
                throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_ELIGIBLE);
            }
            return;
        }
        if (payment.getStatus() != PaymentStatus.AUTHORIZED
                && payment.getStatus() != PaymentStatus.CAPTURED
                && payment.getStatus() != PaymentStatus.INITIATED) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_ELIGIBLE);
        }
    }

    private Customer requireCustomer(CurrentUser user) {
        return customers.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("order"));
    }

    private Order requireOwnedOrder(UUID orderId, Customer customer, CurrentUser user) {
        Order order = orders.findById(orderId)
                .filter(candidate -> candidate.getDeletedAt() == null)
                .filter(candidate -> candidate.belongsToIkalCompany(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("order"));
        if (!order.belongsToCustomer(customer.getId())) {
            throw NotFoundOrAccessDeniedException.forResource("order");
        }
        return order;
    }

    private CustomerInvoice loadInvoice(UUID invoiceId) {
        return invoices.findByIdAndDeletedAtIsNull(invoiceId)
                .orElseThrow(() -> new InvoiceProblemException(InvoiceProblemCode.RECEIPT_NOT_FOUND));
    }

    private void remember(CurrentUser user, String key, UUID orderId, UUID invoiceId) {
        if (idempotencyKeys.findByIkalCompanyIdAndActorUserIdAndIdempotencyKey(
                user.ikalCompanyId(), user.userId(), key).isEmpty()) {
            idempotencyKeys.save(new CustomerInvoiceIdempotencyKey(
                    user.ikalCompanyId(), user.userId(), key, orderId, invoiceId));
        }
    }
}
