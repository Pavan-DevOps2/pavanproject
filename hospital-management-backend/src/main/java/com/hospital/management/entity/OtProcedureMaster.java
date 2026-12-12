package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "ot_procedure_master",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_proc_code", columnNames = "procedureCode")
    },
    indexes = {
        @Index(name = "idx_ot_proc_specialty", columnList = "specialty"),
        @Index(name = "idx_ot_proc_active", columnList = "active")
    }
)
public class OtProcedureMaster extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String procedureCode;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 80)
    private String specialty;

    @Column(length = 32)
    private String icdPcsCode;

    @Column(nullable = false, length = 24)
    private String complexity = "MAJOR"; // MINOR | INTERMEDIATE | MAJOR | SUPER_SPECIALTY

    @Column(nullable = false)
    private Integer defaultDurationMinutes = 90;

    @Column(nullable = false, length = 24)
    private String defaultAnesthesiaType = "GA"; // GA | SPINAL | EPIDURAL | CSE | REGIONAL | SEDATION | LOCAL

    @Column(nullable = false, length = 24)
    private String billingMode = "PACKAGE"; // PACKAGE | ITEMIZED | AAROGYASRI | EHS | INSURANCE

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal opRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipGeneralRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipSpecialRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipIcuRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal surgeonFeePercent = new BigDecimal("45.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal anesthetistFeePercent = new BigDecimal("20.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal otRoomFeePercent = new BigDecimal("35.00");

    @Column(nullable = false)
    private boolean requiresBlood = false;

    @Column(nullable = false)
    private Integer defaultBloodUnits = 0;

    @Column(length = 500)
    private String prepInstructions;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProcedureCode() { return procedureCode; }
    public void setProcedureCode(String procedureCode) { this.procedureCode = procedureCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public String getIcdPcsCode() { return icdPcsCode; }
    public void setIcdPcsCode(String icdPcsCode) { this.icdPcsCode = icdPcsCode; }

    public String getComplexity() { return complexity; }
    public void setComplexity(String complexity) { this.complexity = complexity; }

    public Integer getDefaultDurationMinutes() { return defaultDurationMinutes; }
    public void setDefaultDurationMinutes(Integer defaultDurationMinutes) { this.defaultDurationMinutes = defaultDurationMinutes; }

    public String getDefaultAnesthesiaType() { return defaultAnesthesiaType; }
    public void setDefaultAnesthesiaType(String defaultAnesthesiaType) { this.defaultAnesthesiaType = defaultAnesthesiaType; }

    public String getBillingMode() { return billingMode; }
    public void setBillingMode(String billingMode) { this.billingMode = billingMode; }

    public BigDecimal getOpRate() { return opRate; }
    public void setOpRate(BigDecimal opRate) { this.opRate = opRate; }

    public BigDecimal getIpGeneralRate() { return ipGeneralRate; }
    public void setIpGeneralRate(BigDecimal ipGeneralRate) { this.ipGeneralRate = ipGeneralRate; }

    public BigDecimal getIpSpecialRate() { return ipSpecialRate; }
    public void setIpSpecialRate(BigDecimal ipSpecialRate) { this.ipSpecialRate = ipSpecialRate; }

    public BigDecimal getIpIcuRate() { return ipIcuRate; }
    public void setIpIcuRate(BigDecimal ipIcuRate) { this.ipIcuRate = ipIcuRate; }

    public BigDecimal getSurgeonFeePercent() { return surgeonFeePercent; }
    public void setSurgeonFeePercent(BigDecimal surgeonFeePercent) { this.surgeonFeePercent = surgeonFeePercent; }

    public BigDecimal getAnesthetistFeePercent() { return anesthetistFeePercent; }
    public void setAnesthetistFeePercent(BigDecimal anesthetistFeePercent) { this.anesthetistFeePercent = anesthetistFeePercent; }

    public BigDecimal getOtRoomFeePercent() { return otRoomFeePercent; }
    public void setOtRoomFeePercent(BigDecimal otRoomFeePercent) { this.otRoomFeePercent = otRoomFeePercent; }

    public boolean isRequiresBlood() { return requiresBlood; }
    public void setRequiresBlood(boolean requiresBlood) { this.requiresBlood = requiresBlood; }

    public Integer getDefaultBloodUnits() { return defaultBloodUnits; }
    public void setDefaultBloodUnits(Integer defaultBloodUnits) { this.defaultBloodUnits = defaultBloodUnits; }

    public String getPrepInstructions() { return prepInstructions; }
    public void setPrepInstructions(String prepInstructions) { this.prepInstructions = prepInstructions; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
