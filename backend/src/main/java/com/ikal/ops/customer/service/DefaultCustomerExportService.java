package com.ikal.ops.customer.service;

import com.ikal.ops.analytics.domain.ReportExport;
import com.ikal.ops.analytics.repository.ReportExportRepository;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.api.SortAllowlist;
import com.ikal.ops.common.api.SortDirection;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.dto.*;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.integration.PrivateObjectStorage;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultCustomerExportService implements CustomerExportService {
  private static final String CONTENT_TYPE = "text/csv";
  private static final Duration RETENTION = Duration.ofHours(1);
  private static final SortAllowlist SORT =
      SortAllowlist.builder()
          .allow("createdAt")
          .allow("fullName")
          .allow("status")
          .defaultSort("createdAt", SortDirection.DESC)
          .build();
  private final CustomerRepository customers;
  private final ReportExportRepository exports;
  private final FileAssetRepository files;
  private final PrivateObjectStorage storage;
  private final SignedDownloadService signedDownloads;
  private final CustomerManagementPermissionPolicy permissionPolicy;
  private final PhoneOrderNumberNormalizationService numberNormalization;
  private final AuditService audit;
  private final Clock clock;

  public DefaultCustomerExportService(
      CustomerRepository customers,
      ReportExportRepository exports,
      FileAssetRepository files,
      PrivateObjectStorage storage,
      SignedDownloadService signedDownloads,
      CustomerManagementPermissionPolicy permissionPolicy,
      PhoneOrderNumberNormalizationService numberNormalization,
      AuditService audit,
      Clock clock) {
    this.customers = customers;
    this.exports = exports;
    this.files = files;
    this.storage = storage;
    this.signedDownloads = signedDownloads;
    this.permissionPolicy = permissionPolicy;
    this.numberNormalization = numberNormalization;
    this.audit = audit;
    this.clock = clock;
  }

  @Override
  @Transactional
  public CustomerExportJobResponse create(
      CustomerExportRequest request, String idempotencyKey, CurrentUser user) {
    Objects.requireNonNull(request, "request is required");
    permissionPolicy.requireExport(user);
    String key = requireKey(idempotencyKey);
    if (!StringUtils.hasText(request.query()) && request.status() == null)
      throw new IllegalArgumentException("A customer export must be bounded by a filter");
    String signature = signature(request);
    return exports
        .findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(), key)
        .map(
            existing -> {
              if (!existing.getReportCode().equals(signature))
                throw new IllegalStateException("Idempotency-Key was reused for another export");
              return response(existing, user);
            })
        .orElseGet(() -> createNew(request, key, signature, user));
  }

  @Override
  @Transactional(readOnly = true)
  public CustomerExportJobResponse get(UUID id, CurrentUser user) {
    permissionPolicy.requireExport(user);
    return response(find(id, user), user);
  }

  @Override
  @Transactional
  public CustomerExportDownloadResponse download(UUID id, CurrentUser user) {
    permissionPolicy.requireExport(user);
    ReportExport export = find(id, user);
    if (!clock.instant().isBefore(export.getExpiresAt()))
      throw new IllegalStateException("Customer export has expired");
    FileAsset asset = file(export, user);
    SignedDownloadUrl grant = signedDownloads.createAfterAuthorization(asset, user);
    return new CustomerExportDownloadResponse(
        grant.downloadUrl(), grant.expiresAt(), asset.getSafeDisplayFilename());
  }

  private CustomerExportJobResponse createNew(
      CustomerExportRequest request, String key, String signature, CurrentUser user) {
    String raw = StringUtils.hasText(request.query()) ? request.query().trim() : null;
    String text = raw == null ? null : ArabicSearchNormalizer.normalizeForSearch(raw);
    String phone = raw == null ? null : numberNormalization.normalizePhone(raw);
    if (phone != null && phone.isEmpty()) phone = null;
    Sort sort =
        SORT.toSpringSort(request.sortBy(), request.sortDirection()).and(Sort.by("id").ascending());
    List<CustomerSummary> rows =
        customers
            .searchManagementCustomersNormalized(
                user.ikalCompanyId(),
                request.status(),
                text,
                phone,
                raw,
                PageRequest.of(0, request.maximumRows(), sort))
            .map(CustomerSummary::from)
            .getContent();
    byte[] content = csv(rows);
    String filename = "customers-" + clock.instant().toEpochMilli() + ".csv";
    String storageKey = OpaqueStorageKey.generate();
    storage.storePrivate(
        storageKey, CONTENT_TYPE, content.length, new ByteArrayInputStream(content));
    FileAsset asset =
        files.saveAndFlush(
            FileAsset.trustedGenerated(
                user.ikalCompanyId(),
                null,
                null,
                filename,
                filename,
                storageKey,
                CONTENT_TYPE,
                content.length,
                FilePurpose.REPORT_EXPORT,
                user.userId(),
                sha256(content)));
    var now = clock.instant();
    ReportExport export =
        exports.saveAndFlush(
            new ReportExport(
                user.ikalCompanyId(),
                signature,
                CustomerManagementPermissionPolicy.EXPORT,
                asset.getId(),
                rows.size(),
                user.userId(),
                key,
                now,
                now.plus(RETENTION)));
    audit.recordBulkExport(
        user.ikalCompanyId(),
        null,
        null,
        user.userId(),
        export.getId(),
        "CUSTOMERS",
        "CSV",
        rows.size());
    return response(export, asset);
  }

  private ReportExport find(UUID id, CurrentUser user) {
    return exports
        .findByIdAndIkalCompanyId(id, user.ikalCompanyId())
        .filter(v -> v.getRequiredPermission().equals(CustomerManagementPermissionPolicy.EXPORT))
        .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer_export"));
  }

  private CustomerExportJobResponse response(ReportExport export, CurrentUser user) {
    return response(export, file(export, user));
  }

  private CustomerExportJobResponse response(ReportExport e, FileAsset a) {
    String status = clock.instant().isBefore(e.getExpiresAt()) ? e.getStatus() : "EXPIRED";
    return new CustomerExportJobResponse(
        e.getId(),
        status,
        e.getRowCount(),
        a.getSafeDisplayFilename(),
        a.getContentType(),
        a.getSizeBytes(),
        e.getCreatedAt(),
        e.getCompletedAt(),
        e.getExpiresAt());
  }

  private FileAsset file(ReportExport export, CurrentUser user) {
    return files
        .findAccessibleByIdAndIkalCompanyId(export.getFileAssetId(), user.ikalCompanyId())
        .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer_export"));
  }

  private static byte[] csv(List<CustomerSummary> rows) {
    StringBuilder value =
        new StringBuilder("id,full_name,masked_phone,masked_email,status,created_at\r\n");
    for (CustomerSummary row : rows)
      value
          .append(cell(row.id()))
          .append(',')
          .append(cell(row.fullName()))
          .append(',')
          .append(cell(row.maskedPhone()))
          .append(',')
          .append(cell(row.maskedEmail()))
          .append(',')
          .append(cell(row.status()))
          .append(',')
          .append(cell(row.createdAt()))
          .append("\r\n");
    return value.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static String cell(Object input) {
    if (input == null) return "";
    String value = input.toString();
    if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) value = "'" + value;
    return '"' + value.replace("\"", "\"\"") + '"';
  }

  private static String requireKey(String value) {
    if (value == null || !value.trim().matches("[A-Za-z0-9._:-]{8,128}"))
      throw new IllegalArgumentException("Idempotency-Key is invalid");
    return value.trim();
  }

  private static String signature(CustomerExportRequest value) {
    return "customers-"
        + sha256(
                (Objects.toString(value.query(), "")
                        + "|"
                        + Objects.toString(value.status(), "")
                        + "|"
                        + Objects.toString(value.sortBy(), "")
                        + "|"
                        + Objects.toString(value.sortDirection(), "")
                        + "|"
                        + value.maximumRows())
                    .getBytes(StandardCharsets.UTF_8))
            .substring(0, 32);
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is unavailable", e);
    }
  }
}
