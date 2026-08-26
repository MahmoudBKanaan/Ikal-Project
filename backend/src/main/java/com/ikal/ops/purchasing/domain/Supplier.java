package com.ikal.ops.purchasing.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "purchasing_suppliers")
public class Supplier extends IkalScopedEntity {
    @Column(name="legal_entity_id",nullable=false) private UUID legalEntityId;
    @Column(name="code",nullable=false,length=100) private String code;
    @Column(name="name_en",nullable=false) private String nameEn;
    @Column(name="name_ar",nullable=false) private String nameAr;
    @Column(name="contact_name") private String contactName;
    @Column(name="contact_email") private String contactEmail;
    @Column(name="contact_phone",length=50) private String contactPhone;
    @Column(name="tax_reference",length=80) private String taxReference;
    @Enumerated(EnumType.STRING) @Column(name="status",nullable=false,length=20) private SupplierStatus status;

    protected Supplier() {}
    public Supplier(UUID companyId,UUID legalEntityId,String code,String nameEn,String nameAr,String contactName,String contactEmail,String contactPhone,String taxReference){super(companyId);this.legalEntityId=Objects.requireNonNull(legalEntityId);update(code,nameEn,nameAr,contactName,contactEmail,contactPhone,taxReference,SupplierStatus.ACTIVE);}
    public void update(String code,String nameEn,String nameAr,String contactName,String contactEmail,String contactPhone,String taxReference,SupplierStatus status){this.code=code(code);this.nameEn=text(nameEn,"nameEn");this.nameAr=text(nameAr,"nameAr");this.contactName=optional(contactName);this.contactEmail=optional(contactEmail);this.contactPhone=optional(contactPhone);this.taxReference=optional(taxReference);this.status=Objects.requireNonNull(status);}
    public static String text(String value,String field){if(value==null||value.isBlank())throw new IllegalArgumentException(field+" is required");return value.trim();}
    public static String optional(String value){return value==null||value.isBlank()?null:value.trim();}
    public static String code(String value){String normalized=text(value,"code").toUpperCase(Locale.ROOT);if(!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,99}"))throw new IllegalArgumentException("code is invalid");return normalized;}
    public UUID getLegalEntityId(){return legalEntityId;} public String getCode(){return code;} public String getNameEn(){return nameEn;} public String getNameAr(){return nameAr;} public String getContactName(){return contactName;} public String getContactEmail(){return contactEmail;} public String getContactPhone(){return contactPhone;} public String getTaxReference(){return taxReference;} public SupplierStatus getStatus(){return status;}
}
