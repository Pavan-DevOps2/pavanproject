package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_crossmatches",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_xm_code", columnNames = "crossmatchCode")
    },
    indexes = {
        @Index(name = "idx_bb_xm_req", columnList = "request_id"),
        @Index(name = "idx_bb_xm_unit", columnList = "component_unit_id"),
        @Index(name = "idx_bb_xm_status", columnList = "status")
    }
)
public class BbCrossmatch extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String crossmatchCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_xm_req"))
    private BbBloodRequest bloodRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "component_unit_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_xm_unit"))
    private BbComponentUnit componentUnit;

    @Column(nullable = false, length = 8)
    private String patientBloodGroup;

    @Column(nullable = false, length = 8)
    private String donorBloodGroup;

    @Column(nullable = false, length = 24)
    private String componentRequired;

    @Column(length = 80)
    private String compatibilityMethod = "GEL_CARD";

    @Column(nullable = false, length = 24)
    private String crossmatchResult = "COMPATIBLE";

    @Column(length = 80)
    private String performedBy;

    @Column(length = 80)
    private String verifiedBy;

    private LocalDateTime resultDateTime;
    private LocalDateTime validUntil;

    @Column(nullable = false, length = 24)
    private String status = "RESERVED";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCrossmatchCode() { return crossmatchCode; }
    public void setCrossmatchCode(String crossmatchCode) { this.crossmatchCode = crossmatchCode; }

    public BbBloodRequest getBloodRequest() { return bloodRequest; }
    public void setBloodRequest(BbBloodRequest bloodRequest) { this.bloodRequest = bloodRequest; }

    public BbComponentUnit getComponentUnit() { return componentUnit; }
    public void setComponentUnit(BbComponentUnit componentUnit) { this.componentUnit = componentUnit; }

    public String getPatientBloodGroup() { return patientBloodGroup; }
    public void setPatientBloodGroup(String patientBloodGroup) { this.patientBloodGroup = patientBloodGroup; }

    public String getDonorBloodGroup() { return donorBloodGroup; }
    public void setDonorBloodGroup(String donorBloodGroup) { this.donorBloodGroup = donorBloodGroup; }

    public String getComponentRequired() { return componentRequired; }
    public void setComponentRequired(String componentRequired) { this.componentRequired = componentRequired; }

    public String getCompatibilityMethod() { return compatibilityMethod; }
    public void setCompatibilityMethod(String compatibilityMethod) { this.compatibilityMethod = compatibilityMethod; }

    public String getCrossmatchResult() { return crossmatchResult; }
    public void setCrossmatchResult(String crossmatchResult) { this.crossmatchResult = crossmatchResult; }

    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public LocalDateTime getResultDateTime() { return resultDateTime; }
    public void setResultDateTime(LocalDateTime resultDateTime) { this.resultDateTime = resultDateTime; }

    public LocalDateTime getValidUntil() { return validUntil; }
    public void setValidUntil(LocalDateTime validUntil) { this.validUntil = validUntil; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
