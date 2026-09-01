package com.ikal.ops.file.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.*;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.ResourceConflictException;
import com.ikal.ops.file.domain.*;
import com.ikal.ops.file.dto.*;
import com.ikal.ops.file.mapper.FileAssetMapper;
import com.ikal.ops.file.repository.*;
import com.ikal.ops.security.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One canonical, idempotent KB §61.38 lifecycle for all authenticated IFM file workflows. */
@Service
public class FileLifecycleService {
    private static final List<String> ACCESS=List.of("file.manage","file.sensitive.download");
    private final FileService files;
    private final FileAssetRepository assets;
    private final FileAssetMapper mapper;
    private final FileCommandReceiptRepository receipts;
    private final PermissionService permissions;
    private final AuditService audit;
    private final ObjectMapper json;
    private final Clock clock;
    private final JdbcTemplate jdbc;

    public FileLifecycleService(FileService files,FileAssetRepository assets,FileAssetMapper mapper,
            FileCommandReceiptRepository receipts,PermissionService permissions,AuditService audit,
            ObjectMapper json,Clock clock,JdbcTemplate jdbc) {
        this.files=files; this.assets=assets; this.mapper=mapper; this.receipts=receipts;
        this.permissions=permissions; this.audit=audit; this.json=json; this.clock=clock; this.jdbc=jdbc;
    }

    @Transactional
    public UploadRequestResponse createUploadRequest(CreateUploadRequest request,String key,CurrentUser user) {
        authorize(user); return execute(user.ikalCompanyId(),key,"file-upload-request",request,
                UploadRequestResponse.class,() -> files.createUploadRequest(request,user),
                UploadRequestResponse::uploadRequestId);
    }
    @Transactional
    public FileAssetResponse completeUploadRequest(UUID id,String key,CurrentUser user) {
        authorize(user); return execute(user.ikalCompanyId(),key,"file-upload-complete:"+id,id,
                FileAssetResponse.class,() -> files.completeUpload(id,user),FileAssetResponse::id);
    }
    @Transactional(readOnly=true)
    public FileAssetResponse metadata(UUID id,CurrentUser user) {
        authorize(user); return mapper.toResponse(asset(id,user.ikalCompanyId()));
    }
    @Transactional(readOnly=true)
    public FileScanStatusResponse scanStatus(UUID id,CurrentUser user) {
        authorize(user); return FileScanStatusResponse.from(asset(id,user.ikalCompanyId()));
    }
    @Transactional
    public SignedDownloadUrl downloadUrl(UUID id,String key,CurrentUser user) {
        authorize(user); return execute(user.ikalCompanyId(),key,"file-download-url:"+id,id,
                SignedDownloadUrl.class,() -> files.createDownloadUrl(id,user),ignored -> id);
    }
    @Transactional
    public FileAssetResponse deactivate(UUID id,String key,CurrentUser user) {
        authorize(user); return execute(user.ikalCompanyId(),key,"file-deactivate:"+id,id,
                FileAssetResponse.class,() -> files.deactivate(id,user),FileAssetResponse::id);
    }
    @Transactional
    public FileScanStatusResponse receiveScanResult(FileScanResultRequest request,String key) {
        FileAsset file=assets.findAccessibleById(request.fileId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
        return execute(file.getIkalCompanyId(),key,"file-scanner-result:"+request.fileId(),request,
                FileScanStatusResponse.class,() -> apply(file,request,null),FileScanStatusResponse::fileId);
    }
    @Transactional
    public FileScanStatusResponse setDevScanResult(UUID id,DevFileScanResultRequest request,String key,
            CurrentUser user) {
        authorize(user);
        FileAsset file=asset(id,user.ikalCompanyId());
        return execute(user.ikalCompanyId(),key,"file-dev-scan-result:"+id,request,
                FileScanStatusResponse.class,
                () -> apply(file, request.outcome(), request.sha256(), user),
                FileScanStatusResponse::fileId);
    }

    private FileScanStatusResponse apply(FileAsset file,FileScanResultRequest request,CurrentUser user) {
        return apply(file, request.outcome(), request.sha256(), user);
    }

    private FileScanStatusResponse apply(
            FileAsset file, FileScanStatus outcome, String sha256, CurrentUser user) {
        if(sha256!=null&&file.getSha256()==null) file.assignSha256(sha256);
        switch(outcome) {
            case CLEAN -> file.markVirusScanPassed();
            case INFECTED -> file.markInfected();
            case FAILED -> file.markVirusScanFailed();
            case PENDING -> throw new IllegalArgumentException("scan outcome must be terminal");
        }
        assets.save(file);
        audit.record(AuditCommand.of(file.getIkalCompanyId(), file.getLegalEntityId(), file.getBrandId(),
                user==null?null:user.userId(),"file.scan_result.recorded","FILE_ASSET",file.getId()));
        return FileScanStatusResponse.from(file);
    }
    private FileAsset asset(UUID id,UUID companyId) {
        return assets.findAccessibleByIdAndIkalCompanyId(id,companyId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
    }
    private void authorize(CurrentUser user) {
        Objects.requireNonNull(user,"currentUser is required");
        permissions.requireAny(user,ACCESS,RequiredScope.ikalCompany(user.ikalCompanyId()));
    }
    private <T> T execute(UUID companyId,String key,String operation,Object request,Class<T> type,
            Supplier<T> action,java.util.function.Function<T,UUID> resourceId) {
        String safe=safeKey(key),fingerprint=sha256(operation+"|"+Objects.toString(request));
        jdbc.queryForObject(
                "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(?, 0))",
                Integer.class,
                companyId + "|" + safe);
        Optional<FileCommandReceipt> prior=receipts.findByIkalCompanyIdAndIdempotencyKey(companyId,safe);
        if(prior.isPresent()) {
            FileCommandReceipt value=prior.get();
            if(!value.getOperation().equals(operation)||!value.getRequestFingerprint().equals(fingerprint))
                throw new ResourceConflictException();
            try{return json.readValue(value.getResponseJson(),type);}
            catch(Exception exception){throw new IllegalStateException("stored file command response is invalid",exception);}
        }
        T response=action.get();
        try {
            receipts.save(new FileCommandReceipt(companyId,safe,operation,fingerprint,
                    resourceId.apply(response),json.writeValueAsString(response),clock.instant()));
        } catch(com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("file command response cannot be serialized",exception);
        }
        return response;
    }
    private static String safeKey(String key) {
        if(key==null||!key.trim().matches("[A-Za-z0-9._:-]{8,128}"))
            throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");
        return key.trim();
    }
    private static String sha256(String value) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException exception){throw new IllegalStateException(exception);}
    }
}
