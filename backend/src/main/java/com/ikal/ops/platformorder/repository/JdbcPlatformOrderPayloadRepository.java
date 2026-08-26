package com.ikal.ops.platformorder.repository;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
public class JdbcPlatformOrderPayloadRepository implements PlatformOrderPayloadRepository {
    private final JdbcTemplate jdbc;
    public JdbcPlatformOrderPayloadRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override public Optional<PlatformOrderPayload> claim(UUID channel, UUID account, String external,
            String raw, String hash) {
        List<UUID> ids = jdbc.queryForList("""
                INSERT INTO platform_order_payloads (ikal_company_id,sales_channel_id,
                  integration_account_id,provider_code,external_event_id,external_order_id,
                  raw_payload_json,payload_hash,status)
                SELECT COALESCE(account.ikal_company_id,
                    (SELECT id FROM ikal_companies ORDER BY created_at,id LIMIT 1)),
                    channel.id, ?, channel.code, ?, ?, CAST(? AS jsonb), ?, 'RECEIVED'
                FROM sales_channels channel
                LEFT JOIN integration_accounts account ON account.id=?
                WHERE channel.id=?
                ON CONFLICT DO NOTHING RETURNING id
                """, UUID.class, account, external, external, raw, hash, account, channel);
        return ids.isEmpty() ? Optional.empty() : Optional.of(findById(ids.getFirst()));
    }
    @Override public PlatformOrderPayload findByExternalKey(UUID channel, UUID account, String external) {
        UUID key = account == null ? new UUID(0, 0) : account;
        return jdbc.queryForObject("""
                SELECT id,sales_channel_id,integration_account_id,external_order_id,payload_hash,status,order_id
                FROM platform_order_payloads WHERE sales_channel_id=? AND integration_account_key=?
                AND external_order_id=?
                """, (rs,n) -> map(rs), channel, key, external);
    }
    @Override public Optional<String> findRestrictedRawPayloadById(UUID id) {
        List<String> payloads = jdbc.queryForList(
                "SELECT raw_payload_json::text FROM platform_order_payloads WHERE id=? AND deleted_at IS NULL",
                String.class, id);
        return payloads.stream().findFirst();
    }
    @Override public Optional<String> findRestrictedRawPayloadByIdAndCompanyId(UUID id, UUID companyId) {
        List<String> payloads = jdbc.queryForList("SELECT raw_payload_json::text FROM platform_order_payloads "
                + "WHERE id=? AND ikal_company_id=? AND deleted_at IS NULL", String.class, id, companyId);
        return payloads.stream().findFirst();
    }
    @Override public Optional<PlatformOrderRecord> findRecordByIdAndCompanyId(
            UUID id, UUID companyId, boolean includeRaw) {
        List<PlatformOrderRecord> rows = jdbc.query("SELECT " + recordColumns(includeRaw)
                + " FROM platform_order_payloads WHERE id=? AND ikal_company_id=? AND deleted_at IS NULL",
                (rs,n) -> mapRecord(rs, includeRaw), id, companyId);
        return rows.stream().findFirst();
    }
    @Override public List<PlatformOrderRecord> search(UUID companyId, String providerCode,
            String externalOrderId, String status, int limit, int offset) {
        return jdbc.query("SELECT " + recordColumns(false) + " FROM platform_order_payloads "
                + "WHERE ikal_company_id=? AND deleted_at IS NULL "
                + "AND (? IS NULL OR provider_code=?) "
                + "AND (? IS NULL OR external_order_id ILIKE '%' || ? || '%') "
                + "AND (? IS NULL OR status=?) ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?",
                (rs,n) -> mapRecord(rs, false), companyId, providerCode, providerCode,
                externalOrderId, externalOrderId, status, status, limit, offset);
    }
    @Override public long count(UUID companyId, String providerCode, String externalOrderId,
            String status) {
        Long value = jdbc.queryForObject("SELECT count(*) FROM platform_order_payloads "
                + "WHERE ikal_company_id=? AND deleted_at IS NULL "
                + "AND (? IS NULL OR provider_code=?) "
                + "AND (? IS NULL OR external_order_id ILIKE '%' || ? || '%') "
                + "AND (? IS NULL OR status=?)", Long.class, companyId, providerCode, providerCode,
                externalOrderId, externalOrderId, status, status);
        return value == null ? 0 : value;
    }
    @Override public Optional<PlatformOrderPayload> claimWebhook(UUID companyId, UUID channel,
            UUID account, String provider, String eventId, String external, Long sequence,
            Instant occurredAt, String raw, String hash) {
        List<UUID> ids = jdbc.queryForList("""
                INSERT INTO platform_order_payloads (ikal_company_id,sales_channel_id,
                  integration_account_id,provider_code,external_event_id,external_order_id,
                  event_sequence,provider_occurred_at,raw_payload_json,payload_hash,status)
                VALUES (?,?,?,?,?,?,?, ?,CAST(? AS jsonb),?,'RECEIVED')
                ON CONFLICT DO NOTHING RETURNING id
                """, UUID.class, companyId, channel, account, provider, eventId, external,
                sequence, occurredAt, raw, hash);
        return ids.isEmpty() ? Optional.empty() : Optional.of(findById(ids.getFirst()));
    }
    @Override public Optional<PlatformOrderRecord> findByProviderEvent(String provider, String eventId) {
        List<PlatformOrderRecord> rows = jdbc.query("SELECT " + recordColumns(false)
                + " FROM platform_order_payloads WHERE provider_code=? AND external_event_id=? "
                + "AND deleted_at IS NULL", (rs,n) -> mapRecord(rs, false), provider, eventId);
        return rows.stream().findFirst();
    }
    @Override public Optional<PlatformOrderRecord> findOriginalByExternalOrder(UUID companyId,
            UUID channelId, UUID accountId, String externalOrderId, UUID excludingPayloadId) {
        UUID accountKey = accountId == null ? new UUID(0, 0) : accountId;
        List<PlatformOrderRecord> rows = jdbc.query("SELECT " + recordColumns(false)
                + " FROM platform_order_payloads WHERE ikal_company_id=? AND sales_channel_id=? "
                + "AND integration_account_key=? AND external_order_id=? AND id<>? "
                + "AND deleted_at IS NULL ORDER BY created_at,id LIMIT 1",
                (rs,n) -> mapRecord(rs, false), companyId, channelId, accountKey,
                externalOrderId, excludingPayloadId);
        return rows.stream().findFirst();
    }
    @Override public boolean advanceEventCursor(UUID accountId, long sequence, String eventId) {
        return jdbc.update("""
                INSERT INTO platform_order_event_cursors
                    (integration_account_id,last_sequence,last_external_event_id)
                VALUES (?,?,?)
                ON CONFLICT (integration_account_id) DO UPDATE
                SET last_sequence=EXCLUDED.last_sequence,
                    last_external_event_id=EXCLUDED.last_external_event_id,updated_at=now()
                WHERE platform_order_event_cursors.last_sequence < EXCLUDED.last_sequence
                """, accountId, sequence, eventId) == 1;
    }
    @Override public void markProcessing(UUID id) {
        int changed = jdbc.update("UPDATE platform_order_payloads SET status='PROCESSING',"
                + "processing_attempt_count=processing_attempt_count+1,last_attempt_at=now(),"
                + "failure_code=NULL,last_error=NULL,updated_at=now(),version=version+1 "
                + "WHERE id=? AND status='RECEIVED'", id);
        if (changed != 1) throw new IllegalStateException("payload is not ready for mapping");
    }
    @Override public void markProcessed(UUID id, UUID orderId) { update(id, "PROCESSED", orderId); }
    @Override public void markFailed(UUID id) { markFailed(id, "PROCESSING_ERROR", "Platform order processing failed"); }
    @Override public void markFailed(UUID id, String code, String error) {
        int changed = jdbc.update("UPDATE platform_order_payloads SET status='FAILED',order_id=NULL,"
                + "failure_code=?,last_error=?,updated_at=now(),version=version+1 "
                + "WHERE id=? AND status IN ('RECEIVED','PROCESSING')", code, bounded(error), id);
        if (changed != 1) throw new IllegalStateException("payload cannot fail from its current state");
    }
    @Override public void resetFailed(UUID id) {
        int changed = jdbc.update("UPDATE platform_order_payloads SET status='RECEIVED',"
                + "failure_code=NULL,last_error=NULL,updated_at=now(),version=version+1 "
                + "WHERE id=? AND status='FAILED'", id);
        if (changed != 1) throw new IllegalStateException("only a failed payload can be reprocessed");
    }
    private void update(UUID id, String status, UUID orderId) {
        jdbc.update("UPDATE platform_order_payloads SET status=?, order_id=COALESCE(?,order_id), "
                        + "updated_at=now(), version=version+1 WHERE id=?",
                status, orderId, id);
    }
    private PlatformOrderPayload findById(UUID id) {
        return jdbc.queryForObject("""
                SELECT id,sales_channel_id,integration_account_id,external_order_id,payload_hash,status,order_id
                FROM platform_order_payloads WHERE id=?
                """, (rs,n) -> map(rs), id);
    }
    private static PlatformOrderPayload map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new PlatformOrderPayload(rs.getObject("id",UUID.class),
                rs.getObject("sales_channel_id",UUID.class), rs.getObject("integration_account_id",UUID.class),
                rs.getString("external_order_id"), rs.getString("payload_hash"),
                PlatformPayloadStatus.valueOf(rs.getString("status")), rs.getObject("order_id",UUID.class));
    }
    private static String recordColumns(boolean raw) {
        return "id,ikal_company_id,sales_channel_id,integration_account_id,provider_code,"
                + "external_event_id,external_order_id,event_sequence,provider_occurred_at,payload_hash,"
                + "status,order_id,processing_attempt_count,failure_code,last_error,last_attempt_at,created_at,"
                + (raw ? "raw_payload_json::text AS raw_payload_json" : "NULL::text AS raw_payload_json");
    }
    private static PlatformOrderRecord mapRecord(java.sql.ResultSet rs, boolean raw)
            throws java.sql.SQLException {
        Number sequence = (Number) rs.getObject("event_sequence");
        return new PlatformOrderRecord(rs.getObject("id",UUID.class),
                rs.getObject("ikal_company_id",UUID.class),rs.getObject("sales_channel_id",UUID.class),
                rs.getObject("integration_account_id",UUID.class),rs.getString("provider_code"),
                rs.getString("external_event_id"),rs.getString("external_order_id"),
                sequence == null ? null : sequence.longValue(),
                instant(rs,"provider_occurred_at"),rs.getString("payload_hash"),
                PlatformPayloadStatus.valueOf(rs.getString("status")),rs.getObject("order_id",UUID.class),
                rs.getInt("processing_attempt_count"),rs.getString("failure_code"),
                rs.getString("last_error"),instant(rs,"last_attempt_at"),instant(rs,"created_at"),
                raw ? rs.getString("raw_payload_json") : null);
    }
    private static Instant instant(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
        java.sql.Timestamp value=rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
    private static String bounded(String value) {
        String safe=value==null||value.isBlank()?"Platform order processing failed":value.trim();
        return safe.length()<=1000?safe:safe.substring(0,1000);
    }
}
