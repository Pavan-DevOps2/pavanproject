package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "rad_study",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_rad_study_code", columnNames = "studyCode")
    },
    indexes = {
        @Index(name = "idx_rad_study_name", columnList = "studyName"),
        @Index(name = "idx_rad_study_modality", columnList = "modality_id"),
        @Index(name = "idx_rad_study_active", columnList = "active")
    }
)
public class RadiologyStudy extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String studyCode;

    @Column(nullable = false, length = 160)
    private String studyName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modality_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rad_study_modality"))
    private RadiologyModality modality;

    @Column(length = 80)
    private String bodyPart;

    @Column(nullable = false)
    private boolean contrastApplicable = false;

    @Column(nullable = false)
    private boolean consentRequired = false;

    @Column(length = 400)
    private String prepInstructions;

    @Column(nullable = false)
    private Integer tatHours = 4;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal opRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipGeneralRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipSpecialRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ipIcuRate = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStudyCode() { return studyCode; }
    public void setStudyCode(String studyCode) { this.studyCode = studyCode; }

    public String getStudyName() { return studyName; }
    public void setStudyName(String studyName) { this.studyName = studyName; }

    public RadiologyModality getModality() { return modality; }
    public void setModality(RadiologyModality modality) { this.modality = modality; }

    public String getBodyPart() { return bodyPart; }
    public void setBodyPart(String bodyPart) { this.bodyPart = bodyPart; }

    public boolean isContrastApplicable() { return contrastApplicable; }
    public void setContrastApplicable(boolean contrastApplicable) { this.contrastApplicable = contrastApplicable; }

    public boolean isConsentRequired() { return consentRequired; }
    public void setConsentRequired(boolean consentRequired) { this.consentRequired = consentRequired; }

    public String getPrepInstructions() { return prepInstructions; }
    public void setPrepInstructions(String prepInstructions) { this.prepInstructions = prepInstructions; }

    public Integer getTatHours() { return tatHours; }
    public void setTatHours(Integer tatHours) { this.tatHours = tatHours; }

    public BigDecimal getOpRate() { return opRate; }
    public void setOpRate(BigDecimal opRate) { this.opRate = opRate; }

    public BigDecimal getIpGeneralRate() { return ipGeneralRate; }
    public void setIpGeneralRate(BigDecimal ipGeneralRate) { this.ipGeneralRate = ipGeneralRate; }

    public BigDecimal getIpSpecialRate() { return ipSpecialRate; }
    public void setIpSpecialRate(BigDecimal ipSpecialRate) { this.ipSpecialRate = ipSpecialRate; }

    public BigDecimal getIpIcuRate() { return ipIcuRate; }
    public void setIpIcuRate(BigDecimal ipIcuRate) { this.ipIcuRate = ipIcuRate; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
