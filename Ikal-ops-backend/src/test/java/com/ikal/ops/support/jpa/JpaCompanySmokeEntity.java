package com.ikal.ops.support.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;

@Entity
@Table(name = "ikal_companies")
class JpaCompanySmokeEntity {

    @Id
    private UUID id;

    @Column(name = "name_en", nullable = false)
    private String nameEn;

    @Column(name = "name_ar", nullable = false)
    private String nameAr;

    @Column(nullable = false)
    private String code;

    @Column(name = "country_code", nullable = false)
    private String countryCode;

    @Column(nullable = false)
    private String timezone;

    @Column(name = "default_currency", nullable = false)
    private String defaultCurrency;

    @Column(nullable = false)
    private String status;

    @Version
    @Column(nullable = false)
    private Long version;

    protected JpaCompanySmokeEntity() {
    }

    JpaCompanySmokeEntity(String code) {
        this.id = UUID.randomUUID();
        this.nameEn = "Ikal Test Company";
        this.nameAr = "شركة إدراك للاختبار";
        this.code = code;
        this.countryCode = "SA";
        this.timezone = "Asia/Riyadh";
        this.defaultCurrency = "SAR";
        this.status = "ACTIVE";
    }

    UUID getId() {
        return id;
    }

    Long getVersion() {
        return version;
    }

    void rename(String nameEn) {
        this.nameEn = nameEn;
    }
}
