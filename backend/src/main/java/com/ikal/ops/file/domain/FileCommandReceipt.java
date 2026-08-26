package com.ikal.ops.file.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name="file_command_receipts")
public class FileCommandReceipt {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="ikal_company_id",nullable=false,updatable=false) private UUID ikalCompanyId;
    @Column(name="idempotency_key",nullable=false,updatable=false,length=128) private String idempotencyKey;
    @Column(name="operation",nullable=false,updatable=false,length=100) private String operation;
    @Column(name="request_fingerprint",nullable=false,updatable=false,length=64) private String requestFingerprint;
    @Column(name="resource_id",nullable=false,updatable=false) private UUID resourceId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name="response_json",nullable=false,updatable=false,columnDefinition="jsonb") private String responseJson;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected FileCommandReceipt() { }
    public FileCommandReceipt(UUID companyId,String key,String operation,String fingerprint,
            UUID resourceId,String responseJson,Instant createdAt) {
        this.ikalCompanyId=Objects.requireNonNull(companyId); this.idempotencyKey=Objects.requireNonNull(key);
        this.operation=Objects.requireNonNull(operation); this.requestFingerprint=Objects.requireNonNull(fingerprint);
        this.resourceId=Objects.requireNonNull(resourceId); this.responseJson=Objects.requireNonNull(responseJson);
        this.createdAt=Objects.requireNonNull(createdAt);
    }
    public String getOperation(){return operation;} public String getRequestFingerprint(){return requestFingerprint;}
    public UUID getResourceId(){return resourceId;} public String getResponseJson(){return responseJson;}
}
