package com.ikal.ops.payroll.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "payroll_advance_repayments")
public class AdvanceRepayment extends IkalScopedEntity {
    @Column(name = "advance_id", nullable = false, updatable = false) private UUID advanceId;
    @Column(name = "payroll_run_id", nullable = false, updatable = false) private UUID payrollRunId;
    @Column(name = "employee_id", nullable = false, updatable = false) private UUID employeeId;
    @Column(name = "amount", nullable = false, updatable = false, precision = 19, scale = 4) private BigDecimal amount;
    protected AdvanceRepayment() {}
    public AdvanceRepayment(UUID companyId,UUID advanceId,UUID payrollRunId,UUID employeeId,BigDecimal amount){super(companyId);this.advanceId=Objects.requireNonNull(advanceId);this.payrollRunId=Objects.requireNonNull(payrollRunId);this.employeeId=Objects.requireNonNull(employeeId);if(amount==null||amount.signum()<=0||amount.scale()>4)throw new IllegalArgumentException("repayment amount is invalid");this.amount=amount.setScale(4,RoundingMode.UNNECESSARY);}
    public UUID getAdvanceId(){return advanceId;} public UUID getPayrollRunId(){return payrollRunId;} public UUID getEmployeeId(){return employeeId;} public BigDecimal getAmount(){return amount;}
}
