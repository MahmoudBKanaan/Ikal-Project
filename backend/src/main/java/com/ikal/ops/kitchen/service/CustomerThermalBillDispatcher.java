package com.ikal.ops.kitchen.service;

import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Sends pending customer bills to each outlet's enabled default ESC/POS printer. */
@Component
public class CustomerThermalBillDispatcher {
    private static final byte[] INITIALIZE = new byte[] { 0x1b, 0x40 };
    private static final byte[] CUT = new byte[] { 0x1d, 0x56, 0x00 };
    private final Optional<JdbcTemplate> jdbc;

    public CustomerThermalBillDispatcher(Optional<JdbcTemplate> jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelayString = "${ikal.customer-bill-printing.poll-delay-ms:1000}")
    @Transactional
    public void dispatch() {
        JdbcTemplate database = jdbc.orElse(null);
        if (database == null) return;
        List<Job> jobs = database.query("""
                SELECT j.id,s.host,s.port,j.payload,j.attempt_count
                FROM customer_thermal_bill_jobs j
                JOIN outlet_kitchen_printer_settings s
                  ON s.ikal_company_id=j.ikal_company_id AND s.outlet_id=j.outlet_id
                 AND s.enabled=true AND s.deleted_at IS NULL
                WHERE j.status IN ('PENDING','FAILED') AND j.next_attempt_at<=now()
                  AND j.attempt_count<10
                ORDER BY j.created_at
                LIMIT 10 FOR UPDATE OF j SKIP LOCKED
                """, this::job);
        for (Job job : jobs) send(database, job);
    }

    private void send(JdbcTemplate database, Job job) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(job.host());
            if (addresses.length == 0) throw new IllegalArgumentException("printer host is unresolved");
            for (InetAddress address : addresses) {
                if (!safe(address)) {
                    throw new IllegalArgumentException("printer host must resolve privately");
                }
            }
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(addresses[0], job.port()), 2000);
                socket.setSoTimeout(2000);
                OutputStream output = socket.getOutputStream();
                output.write(INITIALIZE);
                output.write(job.payload().getBytes(StandardCharsets.UTF_8));
                output.write(CUT);
                output.flush();
            }
            database.update("""
                    UPDATE customer_thermal_bill_jobs
                    SET status='PRINTED',printed_at=now(),updated_at=now(),
                        attempt_count=attempt_count+1,last_error=NULL WHERE id=?
                    """, job.id());
        } catch (Exception failure) {
            long delaySeconds = Math.min(300, 5L << Math.min(job.attemptCount(), 5));
            database.update("""
                    UPDATE customer_thermal_bill_jobs
                    SET status='FAILED',updated_at=now(),attempt_count=attempt_count+1,
                        last_error=?,next_attempt_at=? WHERE id=?
                    """, failure.getClass().getSimpleName(),
                    Instant.now().plusSeconds(delaySeconds), job.id());
        }
    }

    private boolean safe(InetAddress address) {
        return address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress();
    }

    private Job job(ResultSet rs, int row) throws SQLException {
        return new Job(rs.getObject("id", UUID.class), rs.getString("host"),
                rs.getInt("port"), rs.getString("payload"), rs.getInt("attempt_count"));
    }

    private record Job(UUID id, String host, int port, String payload, int attemptCount) { }
}
