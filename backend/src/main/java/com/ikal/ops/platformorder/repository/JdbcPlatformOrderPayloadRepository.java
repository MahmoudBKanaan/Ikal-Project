package com.ikal.ops.platformorder.repository;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
public class JdbcPlatformOrderPayloadRepository implements PlatformOrderPayloadRepository {
    private final JdbcTemplate jdbc;
    public JdbcPlatformOrderPayloadRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override public Optional<PlatformOrderPayload> claim(UUID channel, UUID account, String external,
            String raw, String hash) {
        List<UUID> ids = jdbc.queryForList("""
                INSERT INTO platform_order_payloads (sales_channel_id, integration_account_id,
                  external_order_id, raw_payload_json, payload_hash, status)
                VALUES (?, ?, ?, CAST(? AS jsonb), ?, 'RECEIVED')
                ON CONFLICT (sales_channel_id, integration_account_key, external_order_id)
                DO NOTHING RETURNING id
                """, UUID.class, channel, account, external, raw, hash);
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
    @Override public void markProcessing(UUID id) { update(id, "PROCESSING", null); }
    @Override public void markProcessed(UUID id, UUID orderId) { update(id, "PROCESSED", orderId); }
    @Override public void markFailed(UUID id) { update(id, "FAILED", null); }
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
}
