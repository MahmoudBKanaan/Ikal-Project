package com.ikal.ops.hr.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.*;

@Entity @Table(name="employee_assignments")
public class EmployeeAssignment extends IkalScopedEntity {
    @Column(name="employee_id",nullable=false,updatable=false) private UUID employeeId;
    @Column(name="legal_entity_id") private UUID legalEntityId;
    @Column(name="brand_id") private UUID brandId;
    @Column(name="outlet_id") private UUID outletId;
    @Column(name="department_id") private UUID departmentId;
    @Column(name="position_title_en",nullable=false,length=255) private String positionTitleEn;
    @Column(name="position_title_ar",nullable=false,length=255) private String positionTitleAr;
    @Column(name="start_date",nullable=false) private LocalDate startDate;
    @Column(name="end_date") private LocalDate endDate;
    @Enumerated(EnumType.STRING) @Column(name="status",nullable=false,length=20) private EmployeeAssignmentStatus status;
    protected EmployeeAssignment() {}
    public EmployeeAssignment(UUID companyId,UUID employeeId,UUID legalEntityId,UUID brandId,UUID outletId,UUID departmentId,String titleEn,String titleAr,LocalDate startDate,LocalDate endDate){super(companyId);this.employeeId=Objects.requireNonNull(employeeId);update(legalEntityId,brandId,outletId,departmentId,titleEn,titleAr,startDate,endDate);}
    public void update(UUID legalEntityId,UUID brandId,UUID outletId,UUID departmentId,String titleEn,String titleAr,LocalDate startDate,LocalDate endDate){this.legalEntityId=legalEntityId;this.brandId=brandId;this.outletId=outletId;this.departmentId=departmentId;this.positionTitleEn=text(titleEn,"positionTitleEn");this.positionTitleAr=text(titleAr,"positionTitleAr");this.startDate=Objects.requireNonNull(startDate,"startDate is required");if(endDate!=null&&endDate.isBefore(startDate))throw new IllegalArgumentException("endDate cannot precede startDate");this.endDate=endDate;this.status=endDate==null?EmployeeAssignmentStatus.ACTIVE:EmployeeAssignmentStatus.ENDED;}
    private static String text(String value,String field){if(value==null||value.isBlank()||value.length()>255||DangerousHtmlDetection.containsDangerousHtml(value))throw new IllegalArgumentException(field+" is invalid");return value.trim();}
    public UUID getEmployeeId(){return employeeId;} public UUID getLegalEntityId(){return legalEntityId;} public UUID getBrandId(){return brandId;} public UUID getOutletId(){return outletId;} public UUID getDepartmentId(){return departmentId;} public String getPositionTitleEn(){return positionTitleEn;} public String getPositionTitleAr(){return positionTitleAr;} public LocalDate getStartDate(){return startDate;} public LocalDate getEndDate(){return endDate;} public EmployeeAssignmentStatus getStatus(){return status;}
}
