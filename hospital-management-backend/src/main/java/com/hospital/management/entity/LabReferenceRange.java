package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "lab_reference_range",
    indexes = {
        @Index(name = "idx_lab_ref_param", columnList = "parameter_id, active")
    }
)
public class LabReferenceRange extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parameter_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_ref_param"))
    private LabTestParameter parameter;

    @Column(nullable = false, length = 16)
    private String gender = "ALL";

    private Integer minAgeDays;

    private Integer maxAgeDays;

    @Column(precision = 12, scale = 4)
    private BigDecimal normalLow;

    @Column(precision = 12, scale = 4)
    private BigDecimal normalHigh;

    @Column(precision = 12, scale = 4)
    private BigDecimal criticalLow;

    @Column(precision = 12, scale = 4)
    private BigDecimal criticalHigh;

    @Column(length = 160)
    private String displayRange;

    @Column(length = 120)
    private String methodName;

    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Column(length = 300)
    private String applicableConditions;

    @Column(nullable = false)
    private boolean approved = false;

    @Column(length = 80)
    private String approvedBy;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabTestParameter getParameter() { return parameter; }
    public void setParameter(LabTestParameter parameter) { this.parameter = parameter; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public Integer getMinAgeDays() { return minAgeDays; }
    public void setMinAgeDays(Integer minAgeDays) { this.minAgeDays = minAgeDays; }

    public Integer getMaxAgeDays() { return maxAgeDays; }
    public void setMaxAgeDays(Integer maxAgeDays) { this.maxAgeDays = maxAgeDays; }

    public BigDecimal getNormalLow() { return normalLow; }
    public void setNormalLow(BigDecimal normalLow) { this.normalLow = normalLow; }

    public BigDecimal getNormalHigh() { return normalHigh; }
    public void setNormalHigh(BigDecimal normalHigh) { this.normalHigh = normalHigh; }

    public BigDecimal getCriticalLow() { return criticalLow; }
    public void setCriticalLow(BigDecimal criticalLow) { this.criticalLow = criticalLow; }

    public BigDecimal getCriticalHigh() { return criticalHigh; }
    public void setCriticalHigh(BigDecimal criticalHigh) { this.criticalHigh = criticalHigh; }

    public String getDisplayRange() { return displayRange; }
    public void setDisplayRange(String displayRange) { this.displayRange = displayRange; }

    public String getMethodName() { return methodName; }
    public void setMethodName(String methodName) { this.methodName = methodName; }

    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }

    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }

    public String getApplicableConditions() { return applicableConditions; }
    public void setApplicableConditions(String applicableConditions) { this.applicableConditions = applicableConditions; }

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
