package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "service_master",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_service_master_code", columnNames = "code")
    },
    indexes = {
        @Index(name = "idx_service_name", columnList = "name"),
        @Index(name = "idx_service_active", columnList = "active")
    }
)
public class ServiceMaster extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false, foreignKey = @ForeignKey(name = "fk_service_category"))
    private ServiceCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lab_test_id", foreignKey = @ForeignKey(name = "fk_service_lab_test"))
    private LabTest labTest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "radiology_study_id", foreignKey = @ForeignKey(name = "fk_service_rad_study"))
    private RadiologyStudy radiologyStudy;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal opRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipGeneralRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipSpecialRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipIcuRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal taxPercent = BigDecimal.ZERO;

    @Column(name = "fee_type", nullable = false, length = 60)
    private String feeType = "Cash";

    @Column(nullable = false)
    private boolean active = true;

    @PrePersist
    void ensureDefaults() {
        if (feeType == null || feeType.isBlank()) {
            feeType = "Cash";
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public ServiceCategory getCategory() { return category; }
    public void setCategory(ServiceCategory category) { this.category = category; }

    public LabTest getLabTest() { return labTest; }
    public void setLabTest(LabTest labTest) { this.labTest = labTest; }

    public RadiologyStudy getRadiologyStudy() { return radiologyStudy; }
    public void setRadiologyStudy(RadiologyStudy radiologyStudy) { this.radiologyStudy = radiologyStudy; }

    public BigDecimal getOpRate() { return opRate; }
    public void setOpRate(BigDecimal opRate) { this.opRate = opRate; }

    public BigDecimal getIpGeneralRate() { return ipGeneralRate; }
    public void setIpGeneralRate(BigDecimal ipGeneralRate) { this.ipGeneralRate = ipGeneralRate; }

    public BigDecimal getIpSpecialRate() { return ipSpecialRate; }
    public void setIpSpecialRate(BigDecimal ipSpecialRate) { this.ipSpecialRate = ipSpecialRate; }

    public BigDecimal getIpIcuRate() { return ipIcuRate; }
    public void setIpIcuRate(BigDecimal ipIcuRate) { this.ipIcuRate = ipIcuRate; }

    public BigDecimal getTaxPercent() { return taxPercent; }
    public void setTaxPercent(BigDecimal taxPercent) { this.taxPercent = taxPercent; }

    public String getFeeType() { return feeType; }
    public void setFeeType(String feeType) { this.feeType = feeType; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
