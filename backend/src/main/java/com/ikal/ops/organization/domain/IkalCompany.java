package com.ikal.ops.organization.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.money.CurrencyCodes;
import com.ikal.ops.common.money.Currencies;
import com.ikal.ops.common.time.IkalTimeZones;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "ikal_companies")
public class IkalCompany extends BaseEntity {

    private static final String DEFAULT_COUNTRY_CODE = "SA";
    /** Company default timezone (SKB §18.1) — {@link IkalTimeZones#ASIA_RIYADH_ID}. */
    private static final String DEFAULT_TIMEZONE = IkalTimeZones.ASIA_RIYADH_ID;
    /** SAR-first company default (SKB §18.1). */
    private static final String DEFAULT_CURRENCY = CurrencyCodes.SAR;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(name = "timezone", nullable = false, length = 80)
    private String timezone;

    @Column(name = "default_currency", nullable = false, length = 3)
    private String defaultCurrency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private CompanyStatus status;

    protected IkalCompany() {
    }

    public IkalCompany(String nameEn, String nameAr, String code) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.code = requireText(code, "code is required");
        this.countryCode = DEFAULT_COUNTRY_CODE;
        this.timezone = DEFAULT_TIMEZONE;
        this.defaultCurrency = DEFAULT_CURRENCY;
        this.status = CompanyStatus.ACTIVE;
    }

    public void activate() {
        this.status = CompanyStatus.ACTIVE;
    }

    public void suspend(String reason) {
        requireText(reason, "reason is required");
        this.status = CompanyStatus.SUSPENDED;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changeDefaultCurrency(String currency) {
        // SAR-first ISO validation (accepts any valid ISO 4217 code; default remains SAR).
        this.defaultCurrency = Currencies.requireValidIso(currency);
    }

    public void changeTimezone(String timezone) {
        // Valid IANA zone; company default constant is Asia/Riyadh (SKB §18.1).
        this.timezone = IkalTimeZones.requireValidId(timezone);
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getCode() {
        return code;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public String getTimezone() {
        return timezone;
    }

    public String getDefaultCurrency() {
        return defaultCurrency;
    }

    public CompanyStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
