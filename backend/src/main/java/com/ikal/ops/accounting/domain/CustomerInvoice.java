package com.ikal.ops.accounting.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable issued customer invoice / simplified tax invoice snapshot. */
@Entity
@Table(name = "customer_invoices")
public class CustomerInvoice extends IkalScopedEntity {
    @Column(name = "legal_entity_id", nullable = false, updatable = false)
    private UUID legalEntityId;
    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;
    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;
    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;
    @Column(name = "customer_id", updatable = false)
    private UUID customerId;
    @Column(name = "invoice_number", nullable = false, updatable = false, length = 64)
    private String invoiceNumber;
    @Column(name = "invoice_uuid", nullable = false, updatable = false)
    private UUID invoiceUuid;
    @Enumerated(EnumType.STRING)
    @Column(name = "invoice_type", nullable = false, updatable = false, length = 40)
    private InvoiceType invoiceType;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InvoiceStatus status;
    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;
    @Column(name = "supply_at")
    private Instant supplyAt;
    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency;
    @Column(name = "tax_exclusive_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal taxExclusiveTotal;
    @Column(name = "line_discount_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal lineDiscountTotal;
    @Column(name = "order_discount_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal orderDiscountTotal;
    @Column(name = "delivery_charge", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal deliveryCharge;
    @Column(name = "other_allowance_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal otherAllowanceTotal;
    @Column(name = "other_charge_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal otherChargeTotal;
    @Column(name = "tax_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal taxTotal;
    @Column(name = "tax_inclusive_total", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal taxInclusiveTotal;
    @Column(name = "prepaid_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal prepaidAmount;
    @Column(name = "payable_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal payableAmount;
    @Column(name = "payment_method", updatable = false, length = 40)
    private String paymentMethod;
    @Column(name = "order_number_snapshot", updatable = false, length = 24)
    private String orderNumberSnapshot;
    @Column(name = "supplier_legal_name_ar", nullable = false, updatable = false, length = 255)
    private String supplierLegalNameAr;
    @Column(name = "supplier_legal_name_en", nullable = false, updatable = false, length = 255)
    private String supplierLegalNameEn;
    @Column(name = "supplier_vat_number", nullable = false, updatable = false, length = 80)
    private String supplierVatNumber;
    @Column(name = "supplier_cr_number", updatable = false, length = 80)
    private String supplierCrNumber;
    @Column(name = "supplier_cr_scheme", updatable = false, length = 40)
    private String supplierCrScheme;
    @Column(name = "supplier_street", nullable = false, updatable = false, length = 255)
    private String supplierStreet;
    @Column(name = "supplier_building_number", nullable = false, updatable = false, length = 16)
    private String supplierBuildingNumber;
    @Column(name = "supplier_additional_number", updatable = false, length = 16)
    private String supplierAdditionalNumber;
    @Column(name = "supplier_district", updatable = false, length = 120)
    private String supplierDistrict;
    @Column(name = "supplier_city", nullable = false, updatable = false, length = 120)
    private String supplierCity;
    @Column(name = "supplier_province", updatable = false, length = 120)
    private String supplierProvince;
    @Column(name = "supplier_postal_code", nullable = false, updatable = false, length = 16)
    private String supplierPostalCode;
    @Column(name = "supplier_country_code", nullable = false, updatable = false, length = 2)
    private String supplierCountryCode;
    @Column(name = "supplier_branch_identifier", updatable = false, length = 64)
    private String supplierBranchIdentifier;
    @Column(name = "customer_name", updatable = false, length = 255)
    private String customerName;
    @Column(name = "customer_vat_number", updatable = false, length = 80)
    private String customerVatNumber;
    @Column(name = "xml_sha256", length = 64)
    private String xmlSha256;
    @Column(name = "pdf_sha256", length = 64)
    private String pdfSha256;
    @Column(name = "qr_payload")
    private String qrPayload;
    @Column(name = "invoice_counter_value")
    private Long invoiceCounterValue;
    @Column(name = "previous_invoice_hash", length = 128)
    private String previousInvoiceHash;
    @Column(name = "pdf_file_asset_id")
    private UUID pdfFileAssetId;
    @Column(name = "xml_file_asset_id")
    private UUID xmlFileAssetId;
    @Column(name = "zatca_profile_id")
    private UUID zatcaProfileId;
    @Column(name = "zatca_environment", nullable = false, length = 30)
    private String zatcaEnvironment;
    @Column(name = "simulation", nullable = false)
    private boolean simulation;

    protected CustomerInvoice() {
    }

    public CustomerInvoice(UUID companyId, UUID legalEntityId, UUID brandId, UUID outletId,
            UUID orderId, UUID customerId, String invoiceNumber, UUID invoiceUuid,
            InvoiceType invoiceType, Instant issuedAt, Instant supplyAt, String currency,
            BigDecimal taxExclusiveTotal, BigDecimal lineDiscountTotal, BigDecimal orderDiscountTotal,
            BigDecimal deliveryCharge, BigDecimal taxTotal, BigDecimal taxInclusiveTotal,
            BigDecimal prepaidAmount, BigDecimal payableAmount, String paymentMethod,
            String orderNumberSnapshot) {
        super(companyId);
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.outletId = outletId;
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.customerId = customerId;
        this.invoiceNumber = Objects.requireNonNull(invoiceNumber, "invoiceNumber is required");
        this.invoiceUuid = Objects.requireNonNull(invoiceUuid, "invoiceUuid is required");
        this.invoiceType = Objects.requireNonNull(invoiceType, "invoiceType is required");
        this.status = InvoiceStatus.ISSUED;
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt is required");
        this.supplyAt = supplyAt;
        this.currency = Objects.requireNonNull(currency, "currency is required");
        this.taxExclusiveTotal = taxExclusiveTotal;
        this.lineDiscountTotal = lineDiscountTotal;
        this.orderDiscountTotal = orderDiscountTotal;
        this.deliveryCharge = deliveryCharge;
        this.otherAllowanceTotal = BigDecimal.ZERO.setScale(4);
        this.otherChargeTotal = BigDecimal.ZERO.setScale(4);
        this.taxTotal = taxTotal;
        this.taxInclusiveTotal = taxInclusiveTotal;
        this.prepaidAmount = prepaidAmount;
        this.payableAmount = payableAmount;
        this.paymentMethod = paymentMethod;
        this.orderNumberSnapshot = orderNumberSnapshot;
        this.zatcaEnvironment = "SIMULATION";
        this.simulation = true;
    }

    public void assignSupplierSnapshot(
            String legalNameAr, String legalNameEn, String vatNumber, String crNumber,
            String crScheme, String street, String buildingNumber, String additionalNumber,
            String district, String city, String province, String postalCode, String countryCode,
            String branchIdentifier) {
        this.supplierLegalNameAr = legalNameAr;
        this.supplierLegalNameEn = legalNameEn;
        this.supplierVatNumber = vatNumber;
        this.supplierCrNumber = crNumber;
        this.supplierCrScheme = crScheme;
        this.supplierStreet = street;
        this.supplierBuildingNumber = buildingNumber;
        this.supplierAdditionalNumber = additionalNumber;
        this.supplierDistrict = district;
        this.supplierCity = city;
        this.supplierProvince = province;
        this.supplierPostalCode = postalCode;
        this.supplierCountryCode = countryCode;
        this.supplierBranchIdentifier = branchIdentifier;
    }

    public void assignCustomerSnapshot(String customerName, String customerVatNumber) {
        this.customerName = customerName;
        this.customerVatNumber = customerVatNumber;
    }

    public void assignSecurity(String xmlSha256, String pdfSha256, String qrPayload,
            Long invoiceCounterValue, String previousInvoiceHash) {
        this.xmlSha256 = xmlSha256;
        this.pdfSha256 = pdfSha256;
        this.qrPayload = qrPayload;
        this.invoiceCounterValue = invoiceCounterValue;
        this.previousInvoiceHash = previousInvoiceHash;
    }

    public void assignArtifacts(UUID pdfFileAssetId, UUID xmlFileAssetId) {
        this.pdfFileAssetId = pdfFileAssetId;
        this.xmlFileAssetId = xmlFileAssetId;
    }

    public void assignZatcaProfile(UUID zatcaProfileId, String environment, boolean simulation) {
        this.zatcaProfileId = zatcaProfileId;
        this.zatcaEnvironment = environment;
        this.simulation = simulation;
    }

    public UUID getLegalEntityId() { return legalEntityId; }
    public UUID getBrandId() { return brandId; }
    public UUID getOutletId() { return outletId; }
    public UUID getOrderId() { return orderId; }
    public UUID getCustomerId() { return customerId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public UUID getInvoiceUuid() { return invoiceUuid; }
    public InvoiceType getInvoiceType() { return invoiceType; }
    public InvoiceStatus getStatus() { return status; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getSupplyAt() { return supplyAt; }
    public String getCurrency() { return currency; }
    public BigDecimal getTaxExclusiveTotal() { return taxExclusiveTotal; }
    public BigDecimal getLineDiscountTotal() { return lineDiscountTotal; }
    public BigDecimal getOrderDiscountTotal() { return orderDiscountTotal; }
    public BigDecimal getDeliveryCharge() { return deliveryCharge; }
    public BigDecimal getOtherAllowanceTotal() { return otherAllowanceTotal; }
    public BigDecimal getOtherChargeTotal() { return otherChargeTotal; }
    public BigDecimal getTaxTotal() { return taxTotal; }
    public BigDecimal getTaxInclusiveTotal() { return taxInclusiveTotal; }
    public BigDecimal getPrepaidAmount() { return prepaidAmount; }
    public BigDecimal getPayableAmount() { return payableAmount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getOrderNumberSnapshot() { return orderNumberSnapshot; }
    public String getSupplierLegalNameAr() { return supplierLegalNameAr; }
    public String getSupplierLegalNameEn() { return supplierLegalNameEn; }
    public String getSupplierVatNumber() { return supplierVatNumber; }
    public String getSupplierCrNumber() { return supplierCrNumber; }
    public String getSupplierCrScheme() { return supplierCrScheme; }
    public String getSupplierStreet() { return supplierStreet; }
    public String getSupplierBuildingNumber() { return supplierBuildingNumber; }
    public String getSupplierAdditionalNumber() { return supplierAdditionalNumber; }
    public String getSupplierDistrict() { return supplierDistrict; }
    public String getSupplierCity() { return supplierCity; }
    public String getSupplierProvince() { return supplierProvince; }
    public String getSupplierPostalCode() { return supplierPostalCode; }
    public String getSupplierCountryCode() { return supplierCountryCode; }
    public String getSupplierBranchIdentifier() { return supplierBranchIdentifier; }
    public String getCustomerName() { return customerName; }
    public String getCustomerVatNumber() { return customerVatNumber; }
    public String getXmlSha256() { return xmlSha256; }
    public String getPdfSha256() { return pdfSha256; }
    public String getQrPayload() { return qrPayload; }
    public Long getInvoiceCounterValue() { return invoiceCounterValue; }
    public String getPreviousInvoiceHash() { return previousInvoiceHash; }
    public UUID getPdfFileAssetId() { return pdfFileAssetId; }
    public UUID getXmlFileAssetId() { return xmlFileAssetId; }
    public UUID getZatcaProfileId() { return zatcaProfileId; }
    public String getZatcaEnvironment() { return zatcaEnvironment; }
    public boolean isSimulation() { return simulation; }
}
