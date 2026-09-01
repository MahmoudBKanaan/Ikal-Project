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

/** Sends durable jobs to private-network ESC/POS printers and retries bounded failures. */
@Component
public class KitchenPrintJobDispatcher {
    private static final byte[] CUT = new byte[] { 0x1d, 0x56, 0x00 };
    private final Optional<JdbcTemplate> jdbc;

    public KitchenPrintJobDispatcher(Optional<JdbcTemplate> jdbc) { this.jdbc = jdbc; }

    @Scheduled(fixedDelayString = "${ikal.kitchen-printing.poll-delay-ms:5000}")
    @Transactional
    public void dispatch() {
        JdbcTemplate database = jdbc.orElse(null);
        if (database == null) return;
        List<Job> jobs = database.query("""
                SELECT id,printer_host,printer_port,payload,attempt_count
                FROM kitchen_print_jobs
                WHERE status IN ('PENDING','FAILED') AND next_attempt_at<=now()
                  AND attempt_count<10
                ORDER BY created_at
                LIMIT 10 FOR UPDATE SKIP LOCKED
                """, this::job);
        for (Job job : jobs) send(database, job);
    }

    private void send(JdbcTemplate database, Job job) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(job.host());
            if (addresses.length == 0) throw new IllegalArgumentException("printer host is unresolved");
            for (InetAddress address : addresses) {
                if (!safe(address)) throw new IllegalArgumentException("printer host must resolve privately");
            }
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(addresses[0], job.port()), 2000);
                socket.setSoTimeout(2000);
                OutputStream output = socket.getOutputStream();
                output.write(job.payload().getBytes(StandardCharsets.UTF_8));
                output.write(CUT);
                output.flush();
            }
            database.update("""
                    UPDATE kitchen_print_jobs SET status='PRINTED',printed_at=now(),
                      updated_at=now(),attempt_count=attempt_count+1,last_error=NULL WHERE id=?
                    """, job.id());
        } catch (Exception failure) {
            String safeMessage = failure.getClass().getSimpleName();
            long delaySeconds = Math.min(300, 5L << Math.min(job.attemptCount(), 5));
            database.update("""
                    UPDATE kitchen_print_jobs SET status='FAILED',updated_at=now(),
                      attempt_count=attempt_count+1,last_error=?,
                      next_attempt_at=? WHERE id=?
                    """, safeMessage, Instant.now().plusSeconds(delaySeconds), job.id());
        }
    }

    private boolean safe(InetAddress address) {
        return address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress();
    }

    private Job job(ResultSet rs, int row) throws SQLException {
        return new Job(rs.getObject("id", UUID.class), rs.getString("printer_host"),
                rs.getInt("printer_port"), rs.getString("payload"), rs.getInt("attempt_count"));
    }

    private record Job(UUID id, String host, int port, String payload, int attemptCount) { }
}
