package com.ikal.ops.kitchen.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.kitchen.dto.OutletKitchenPrinterRequest;
import com.ikal.ops.kitchen.dto.OutletKitchenPrinterResponse;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutletKitchenPrinterService {
    private static final List<String> READ = List.of("config.read", "config.manage", "kitchen.manage");
    private static final List<String> MANAGE = List.of("config.manage", "kitchen.manage");

    private final JdbcTemplate jdbc;
    private final OutletRepository outlets;
    private final PermissionService permissions;

    public OutletKitchenPrinterService(JdbcTemplate jdbc, OutletRepository outlets,
            PermissionService permissions) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.outlets = Objects.requireNonNull(outlets);
        this.permissions = Objects.requireNonNull(permissions);
    }

    @Transactional(readOnly = true)
    public OutletKitchenPrinterResponse get(UUID outletId, CurrentUser user) {
        requireOutlet(outletId, user, READ);
        return jdbc.query("""
                SELECT * FROM outlet_kitchen_printer_settings
                WHERE ikal_company_id=? AND outlet_id=? AND deleted_at IS NULL
                """, this::response, user.ikalCompanyId(), outletId).stream().findFirst()
                .orElse(null);
    }

    @Transactional
    public OutletKitchenPrinterResponse save(UUID outletId,
            OutletKitchenPrinterRequest request, CurrentUser user) {
        requireOutlet(outletId, user, MANAGE);
        String displayName = request.displayName().trim();
        String host = request.host().trim().toLowerCase(java.util.Locale.ROOT);
        UUID existingId = jdbc.query("""
                SELECT id FROM outlet_kitchen_printer_settings
                WHERE ikal_company_id=? AND outlet_id=? AND deleted_at IS NULL
                """, (rs, row) -> rs.getObject("id", UUID.class),
                user.ikalCompanyId(), outletId).stream().findFirst().orElse(null);
        if (existingId == null) {
            if (request.version() != 0) throw new OptimisticLockingFailureException("printer version changed");
            UUID id = UUID.randomUUID();
            jdbc.update("""
                    INSERT INTO outlet_kitchen_printer_settings
                      (id,ikal_company_id,outlet_id,display_name,host,port,enabled,
                       created_by,updated_by)
                    VALUES (?,?,?,?,?,?,?,?,?)
                    """, id, user.ikalCompanyId(), outletId, displayName, host,
                    request.port(), request.enabled(), user.userId(), user.userId());
        } else {
            int updated = jdbc.update("""
                    UPDATE outlet_kitchen_printer_settings
                    SET display_name=?,host=?,port=?,enabled=?,updated_at=now(),
                        updated_by=?,version=version+1
                    WHERE id=? AND version=? AND deleted_at IS NULL
                    """, displayName, host, request.port(), request.enabled(), user.userId(),
                    existingId, request.version());
            if (updated != 1) throw new OptimisticLockingFailureException("printer version changed");
        }
        if (request.enabled()) {
            jdbc.update("""
                    UPDATE customer_thermal_bill_jobs
                    SET status='PENDING',attempt_count=0,next_attempt_at=now(),
                        last_error=NULL,updated_at=now()
                    WHERE ikal_company_id=? AND outlet_id=? AND status='FAILED'
                    """, user.ikalCompanyId(), outletId);
        }
        return get(outletId, user);
    }

    private Outlet requireOutlet(UUID id, CurrentUser user, List<String> permissionCodes) {
        Outlet outlet = outlets.findAccessibleById(id)
                .filter(value -> value.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("outlet"));
        RequiredScope company = RequiredScope.ikalCompany(user.ikalCompanyId());
        if (permissionCodes.stream().anyMatch(code -> permissions.hasPermission(user, code, company))) {
            return outlet;
        }
        permissions.requireAny(user, permissionCodes, RequiredScope.outlet(id));
        return outlet;
    }

    private OutletKitchenPrinterResponse response(ResultSet rs, int row) throws SQLException {
        return new OutletKitchenPrinterResponse(
                rs.getObject("id", UUID.class), rs.getObject("outlet_id", UUID.class),
                rs.getString("display_name"), rs.getString("host"), rs.getInt("port"),
                rs.getBoolean("enabled"), rs.getLong("version"),
                rs.getTimestamp("updated_at").toInstant());
    }
}
