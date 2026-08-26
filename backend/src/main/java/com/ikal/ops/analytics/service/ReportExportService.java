package com.ikal.ops.analytics.service;

import com.ikal.ops.analytics.domain.ReportExport;
import com.ikal.ops.analytics.dto.ReportExportResponse;
import com.ikal.ops.analytics.repository.ReportExportRepository;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.integration.PrivateObjectStorage;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates bounded private CSV artifacts and exposes their tenant-safe download metadata. */
@Service
public class ReportExportService {
    private static final Duration RETENTION = Duration.ofHours(1);
    private static final String CONTENT_TYPE = "text/csv";

    private final ReportExportRepository exports;
    private final FileAssetRepository files;
    private final PrivateObjectStorage storage;
    private final SignedDownloadService signedDownloads;
    private final PermissionService permissions;
    private final AuditService audit;
    private final Clock clock;

    public ReportExportService(
            ReportExportRepository exports,
            FileAssetRepository files,
            PrivateObjectStorage storage,
            SignedDownloadService signedDownloads,
            PermissionService permissions,
            AuditService audit,
            Clock clock) {
        this.exports = exports;
        this.files = files;
        this.storage = storage;
        this.signedDownloads = signedDownloads;
        this.permissions = permissions;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public ReportExportResponse create(
            String reportCode,
            long rowCount,
            String requiredPermission,
            String idempotencyKey,
            CurrentUser user) {
        String code = requireCode(reportCode);
        String key = requireKey(idempotencyKey);
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        require(user, requiredPermission, scope);
        byte[] content = ("reportCode,rowCount\r\n"
                        + code + "," + rowCount + "\r\n")
                .getBytes(StandardCharsets.UTF_8);
        return create(code, rowCount, requiredPermission, key, content, scope, user);
    }

    @Transactional
    public ReportExportResponse createAggregate(
            String reportCode, List<String> columns, List<Map<String, String>> rows,
            String requiredPermission, String idempotencyKey, RequiredScope scope, CurrentUser user) {
        String code = requireCode(reportCode);
        String key = requireKey(idempotencyKey);
        require(user, requiredPermission, scope);
        if (columns == null || columns.isEmpty() || columns.size() > 50) {
            throw new IllegalArgumentException("report export columns are invalid");
        }
        if (rows == null || rows.size() > 100) {
            throw new IllegalArgumentException("report export exceeds the bounded row limit");
        }
        StringBuilder csv = new StringBuilder();
        csv.append(columns.stream().map(ReportExportService::csvCell)
                .collect(java.util.stream.Collectors.joining(","))).append("\r\n");
        for (Map<String, String> row : rows) {
            csv.append(columns.stream().map(column -> csvCell(row.get(column)))
                    .collect(java.util.stream.Collectors.joining(","))).append("\r\n");
        }
        return create(code, rows.size(), requiredPermission, key,
                csv.toString().getBytes(StandardCharsets.UTF_8), scope, user);
    }

    private ReportExportResponse create(
            String code, long rowCount, String requiredPermission, String key,
            byte[] content, RequiredScope scope, CurrentUser user) {
        String fingerprint = sha256(content);
        return exports.findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(), key)
                .map(existing -> {
                    if (!existing.getReportCode().equals(code)
                            || !existing.getRequiredPermission().equals(requiredPermission)
                            || !existing.getRequestFingerprint().equals(fingerprint)
                            || !existing.getScopeType().equals(scope.type().name())
                            || !existing.getScopeId().equals(scope.resourceId())) {
                        throw new IllegalStateException(
                                "Idempotency-Key was reused for a different report export");
                    }
                    return response(existing, user, false);
                })
                .orElseGet(() -> createNew(
                        code, rowCount, requiredPermission, key, fingerprint, content, scope, user));
    }

    @Transactional
    public ReportExportResponse get(UUID id, CurrentUser user) {
        ReportExport export = exports.findByIdAndIkalCompanyId(id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("report_export"));
        require(user, export.getRequiredPermission(), new RequiredScope(
                ScopeType.valueOf(export.getScopeType()), export.getScopeId()));
        return response(export, user, true);
    }

    private ReportExportResponse createNew(
            String code, long rowCount, String permission, String key,
            String fingerprint, byte[] content, RequiredScope scope, CurrentUser user) {
        if (rowCount < 0) throw new IllegalArgumentException("rowCount must not be negative");
        Instant now = clock.instant();
        String filename = "report-" + code + ".csv";
        String storageKey = OpaqueStorageKey.generate();
        storage.storePrivate(storageKey, CONTENT_TYPE, content.length, new ByteArrayInputStream(content));
        FileAsset asset = files.saveAndFlush(FileAsset.trustedGenerated(
                user.ikalCompanyId(), null, null, filename, filename, storageKey, CONTENT_TYPE,
                content.length, FilePurpose.REPORT_EXPORT, user.userId(), sha256(content)));
        ReportExport export = exports.saveAndFlush(new ReportExport(
                user.ikalCompanyId(), code, permission, asset.getId(), rowCount, user.userId(), key,
                fingerprint, scope.type().name(), scope.resourceId(), now, now.plus(RETENTION)));
        audit.recordBulkExport(
                user.ikalCompanyId(), null, null, user.userId(), export.getId(), code, "CSV", rowCount);
        return response(export, asset, user, false);
    }

    private ReportExportResponse response(
            ReportExport export, CurrentUser user, boolean includeDownload) {
        FileAsset asset = files.findAccessibleByIdAndIkalCompanyId(
                        export.getFileAssetId(), user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("report_export"));
        return response(export, asset, user, includeDownload);
    }

    private ReportExportResponse response(
            ReportExport export, FileAsset asset, CurrentUser user, boolean includeDownload) {
        boolean expired = !clock.instant().isBefore(export.getExpiresAt());
        SignedDownloadUrl download = expired || !includeDownload
                ? null
                : signedDownloads.createAfterAuthorization(asset, user);
        return new ReportExportResponse(
                export.getId(), export.getReportCode(), expired ? "EXPIRED" : export.getStatus(),
                export.getRowCount(), asset.getId(), asset.getSafeDisplayFilename(),
                asset.getContentType(), asset.getSizeBytes(),
                download == null ? null : download.downloadUrl(),
                download == null ? null : download.expiresAt(),
                export.getCreatedAt(), export.getCompletedAt(), export.getExpiresAt());
    }

    private void require(CurrentUser user, String permission, RequiredScope scope) {
        Objects.requireNonNull(user, "currentUser is required");
        if (!"analytics.export".equals(permission) && !"audit.export".equals(permission)) {
            throw new IllegalArgumentException("unsupported report export permission");
        }
        permissions.require(user, permission, scope);
    }

    private static String requireCode(String value) {
        if (value == null || !value.matches("[a-z0-9-]{1,80}")) {
            throw new IllegalArgumentException("report code is invalid");
        }
        return value;
    }

    private static String requireKey(String value) {
        if (value == null || !value.trim().matches("[A-Za-z0-9._:-]{8,128}")) {
            throw new IllegalArgumentException("Idempotency-Key is required and invalid");
        }
        return value.trim();
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
