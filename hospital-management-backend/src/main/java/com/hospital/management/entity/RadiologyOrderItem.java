package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "rad_order_item",
    indexes = {
        @Index(name = "idx_rad_item_order", columnList = "rad_order_id"),
        @Index(name = "idx_rad_item_study", columnList = "study_id"),
        @Index(name = "idx_rad_item_status", columnList = "itemStatus"),
        @Index(name = "idx_rad_item_modality_type", columnList = "modalityType")
    }
)
public class RadiologyOrderItem extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rad_order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rad_item_order"))
    private RadiologyOrder radOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rad_item_study"))
    private RadiologyStudy study;

    @Column(nullable = false, length = 32)
    private String studyCode;

    @Column(nullable = false, length = 160)
    private String studyName;

    @Column(nullable = false, length = 24)
    private String modalityType;

    @Column(nullable = false, length = 120)
    private String modalityName;

    @Column(nullable = false)
    private Integer tatHours = 4;

    @Column(nullable = false, length = 24)
    private String itemStatus = "ORDERED"; // ORDERED | SCHEDULED | SCAN_COMPLETED | REPORTED | VERIFIED | CANCELLED

    // Scheduling & Pre-Scan Safety
    private LocalDateTime scheduledAt;

    @Column(length = 80)
    private String modalityRoom;

    @Column(nullable = false)
    private boolean portableScan = false;

    @Column(nullable = false, length = 16)
    private String contrastUsed = "NONE"; // NONE | IV | ORAL | BOTH

    @Column(length = 240)
    private String contrastDetails;

    @Column(nullable = false)
    private boolean allergyScreened = false;

    @Column(length = 120)
    private String renalCreatinineEgfr;

    @Column(nullable = false, length = 24)
    private String pregnancyScreened = "N/A"; // N/A | NEGATIVE | PREGNANT_CAUTION

    @Column(nullable = false)
    private boolean consentObtained = false;

    // Acquisition (Technician)
    @Column(length = 120)
    private String performedBy;

    private LocalDateTime scanCompletedAt;

    @Column(length = 240)
    private String exposureOrDoseNotes;

    private Integer filmsOrMediaCount = 0;

    @Column(length = 400)
    private String pacsOrImageLink;

    @Column(length = 600)
    private String technicianNotes;

    // Reporting & Verification (Radiologist)
    @Column(length = 800)
    private String technique;

    @Column(length = 4000)
    private String findings;

    @Column(length = 2000)
    private String impression;

    @Column(length = 1000)
    private String recommendation;

    @Column(nullable = false)
    private boolean criticalFinding = false;

    @Column(length = 200)
    private String criticalNotifiedTo;

    @Column(length = 120)
    private String reportedBy;

    private LocalDateTime reportedAt;

    @Column(length = 120)
    private String verifiedBy;

    private LocalDateTime verifiedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RadiologyOrder getRadOrder() { return radOrder; }
    public void setRadOrder(RadiologyOrder radOrder) { this.radOrder = radOrder; }

    public RadiologyStudy getStudy() { return study; }
    public void setStudy(RadiologyStudy study) { this.study = study; }

    public String getStudyCode() { return studyCode; }
    public void setStudyCode(String studyCode) { this.studyCode = studyCode; }

    public String getStudyName() { return studyName; }
    public void setStudyName(String studyName) { this.studyName = studyName; }

    public String getModalityType() { return modalityType; }
    public void setModalityType(String modalityType) { this.modalityType = modalityType; }

    public String getModalityName() { return modalityName; }
    public void setModalityName(String modalityName) { this.modalityName = modalityName; }

    public Integer getTatHours() { return tatHours; }
    public void setTatHours(Integer tatHours) { this.tatHours = tatHours; }

    public String getItemStatus() { return itemStatus; }
    public void setItemStatus(String itemStatus) { this.itemStatus = itemStatus; }

    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

    public String getModalityRoom() { return modalityRoom; }
    public void setModalityRoom(String modalityRoom) { this.modalityRoom = modalityRoom; }

    public boolean isPortableScan() { return portableScan; }
    public void setPortableScan(boolean portableScan) { this.portableScan = portableScan; }

    public String getContrastUsed() { return contrastUsed; }
    public void setContrastUsed(String contrastUsed) { this.contrastUsed = contrastUsed; }

    public String getContrastDetails() { return contrastDetails; }
    public void setContrastDetails(String contrastDetails) { this.contrastDetails = contrastDetails; }

    public boolean isAllergyScreened() { return allergyScreened; }
    public void setAllergyScreened(boolean allergyScreened) { this.allergyScreened = allergyScreened; }

    public String getRenalCreatinineEgfr() { return renalCreatinineEgfr; }
    public void setRenalCreatinineEgfr(String renalCreatinineEgfr) { this.renalCreatinineEgfr = renalCreatinineEgfr; }

    public String getPregnancyScreened() { return pregnancyScreened; }
    public void setPregnancyScreened(String pregnancyScreened) { this.pregnancyScreened = pregnancyScreened; }

    public boolean isConsentObtained() { return consentObtained; }
    public void setConsentObtained(boolean consentObtained) { this.consentObtained = consentObtained; }

    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    public LocalDateTime getScanCompletedAt() { return scanCompletedAt; }
    public void setScanCompletedAt(LocalDateTime scanCompletedAt) { this.scanCompletedAt = scanCompletedAt; }

    public String getExposureOrDoseNotes() { return exposureOrDoseNotes; }
    public void setExposureOrDoseNotes(String exposureOrDoseNotes) { this.exposureOrDoseNotes = exposureOrDoseNotes; }

    public Integer getFilmsOrMediaCount() { return filmsOrMediaCount; }
    public void setFilmsOrMediaCount(Integer filmsOrMediaCount) { this.filmsOrMediaCount = filmsOrMediaCount; }

    public String getPacsOrImageLink() { return pacsOrImageLink; }
    public void setPacsOrImageLink(String pacsOrImageLink) { this.pacsOrImageLink = pacsOrImageLink; }

    public String getTechnicianNotes() { return technicianNotes; }
    public void setTechnicianNotes(String technicianNotes) { this.technicianNotes = technicianNotes; }

    public String getTechnique() { return technique; }
    public void setTechnique(String technique) { this.technique = technique; }

    public String getFindings() { return findings; }
    public void setFindings(String findings) { this.findings = findings; }

    public String getImpression() { return impression; }
    public void setImpression(String impression) { this.impression = impression; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }

    public boolean isCriticalFinding() { return criticalFinding; }
    public void setCriticalFinding(boolean criticalFinding) { this.criticalFinding = criticalFinding; }

    public String getCriticalNotifiedTo() { return criticalNotifiedTo; }
    public void setCriticalNotifiedTo(String criticalNotifiedTo) { this.criticalNotifiedTo = criticalNotifiedTo; }

    public String getReportedBy() { return reportedBy; }
    public void setReportedBy(String reportedBy) { this.reportedBy = reportedBy; }

    public LocalDateTime getReportedAt() { return reportedAt; }
    public void setReportedAt(LocalDateTime reportedAt) { this.reportedAt = reportedAt; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
