package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "lab_order_test",
    indexes = {
        @Index(name = "idx_lab_ot_order", columnList = "lab_order_id"),
        @Index(name = "idx_lab_ot_status", columnList = "status")
    }
)
public class LabOrderTest extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lab_order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_ot_order"))
    private LabOrder labOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lab_test_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_ot_test"))
    private LabTest labTest;

    @Column(nullable = false, length = 32)
    private String testCodeSnapshot;

    @Column(nullable = false, length = 160)
    private String testNameSnapshot;

    @Column(length = 120)
    private String departmentNameSnapshot;

    @Column(nullable = false, length = 32)
    private String testTypeSnapshot;

    @Column(length = 32)
    private String sampleCodeSnapshot;

    @Column(length = 120)
    private String sampleNameSnapshot;

    @Column(length = 32)
    private String templateCodeSnapshot;

    @Column(length = 24)
    private String templateTypeSnapshot;

    @Column(length = 140)
    private String templateNameSnapshot;

    @Column(length = 120)
    private String signatoryTitleSnapshot;

    @Column(length = 400)
    private String headerNoteSnapshot;

    @Column(length = 600)
    private String footerDisclaimerSnapshot;

    @Lob
    private String technicianSignatureSnapshot;

    @Lob
    private String administratorSignatureSnapshot;

    @Lob
    private String pathologistSignatureSnapshot;

    @Column(length = 40)
    private String sampleBarcode;

    private LocalDateTime collectedAt;
    private LocalDateTime enteredAt;
    @Column(length = 80)
    private String enteredBy;

    private LocalDateTime verifiedAt;
    @Column(length = 80)
    private String verifiedBy;

    @Column(nullable = false, length = 24)
    private String status = "PENDING"; // PENDING | COLLECTED | ENTERED | VERIFIED

    @Column(columnDefinition = "TEXT")
    private String descriptiveFindings;

    @Column(columnDefinition = "TEXT")
    private String descriptiveImpression;

    @Column(length = 160)
    private String cultureOrganism;

    @Column(length = 120)
    private String cultureColonyCount;

    @Column(columnDefinition = "TEXT")
    private String sensitivityJson;

    @Column(length = 500)
    private String pathologistNote;

    @Column(nullable = false)
    private boolean chargedToIp = false;

    private Boolean sampleRejected = false;

    @Column(length = 300)
    private String sampleRejectionReason;

    private LocalDateTime sampleRejectedAt;

    @Column(length = 80)
    private String sampleRejectedBy;

    private Integer redrawCount = 0;

    @Column(length = 200)
    private String criticalNotifiedTo;

    private LocalDateTime criticalNotifiedAt;

    @Column(length = 80)
    private String criticalNotifiedBy;

    @Column(length = 400)
    private String criticalNotificationNote;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabOrder getLabOrder() { return labOrder; }
    public void setLabOrder(LabOrder labOrder) { this.labOrder = labOrder; }

    public LabTest getLabTest() { return labTest; }
    public void setLabTest(LabTest labTest) { this.labTest = labTest; }

    public String getTestCodeSnapshot() { return testCodeSnapshot; }
    public void setTestCodeSnapshot(String testCodeSnapshot) { this.testCodeSnapshot = testCodeSnapshot; }

    public String getTestNameSnapshot() { return testNameSnapshot; }
    public void setTestNameSnapshot(String testNameSnapshot) { this.testNameSnapshot = testNameSnapshot; }

    public String getDepartmentNameSnapshot() { return departmentNameSnapshot; }
    public void setDepartmentNameSnapshot(String departmentNameSnapshot) { this.departmentNameSnapshot = departmentNameSnapshot; }

    public String getTestTypeSnapshot() { return testTypeSnapshot; }
    public void setTestTypeSnapshot(String testTypeSnapshot) { this.testTypeSnapshot = testTypeSnapshot; }

    public String getSampleCodeSnapshot() { return sampleCodeSnapshot; }
    public void setSampleCodeSnapshot(String sampleCodeSnapshot) { this.sampleCodeSnapshot = sampleCodeSnapshot; }

    public String getSampleNameSnapshot() { return sampleNameSnapshot; }
    public void setSampleNameSnapshot(String sampleNameSnapshot) { this.sampleNameSnapshot = sampleNameSnapshot; }

    public String getTemplateCodeSnapshot() { return templateCodeSnapshot; }
    public void setTemplateCodeSnapshot(String templateCodeSnapshot) { this.templateCodeSnapshot = templateCodeSnapshot; }

    public String getTemplateTypeSnapshot() { return templateTypeSnapshot; }
    public void setTemplateTypeSnapshot(String templateTypeSnapshot) { this.templateTypeSnapshot = templateTypeSnapshot; }

    public String getTemplateNameSnapshot() { return templateNameSnapshot; }
    public void setTemplateNameSnapshot(String templateNameSnapshot) { this.templateNameSnapshot = templateNameSnapshot; }

    public String getSignatoryTitleSnapshot() { return signatoryTitleSnapshot; }
    public void setSignatoryTitleSnapshot(String signatoryTitleSnapshot) { this.signatoryTitleSnapshot = signatoryTitleSnapshot; }

    public String getHeaderNoteSnapshot() { return headerNoteSnapshot; }
    public void setHeaderNoteSnapshot(String headerNoteSnapshot) { this.headerNoteSnapshot = headerNoteSnapshot; }

    public String getFooterDisclaimerSnapshot() { return footerDisclaimerSnapshot; }
    public void setFooterDisclaimerSnapshot(String footerDisclaimerSnapshot) { this.footerDisclaimerSnapshot = footerDisclaimerSnapshot; }

    public String getTechnicianSignatureSnapshot() { return technicianSignatureSnapshot; }
    public void setTechnicianSignatureSnapshot(String technicianSignatureSnapshot) { this.technicianSignatureSnapshot = technicianSignatureSnapshot; }

    public String getAdministratorSignatureSnapshot() { return administratorSignatureSnapshot; }
    public void setAdministratorSignatureSnapshot(String administratorSignatureSnapshot) { this.administratorSignatureSnapshot = administratorSignatureSnapshot; }

    public String getPathologistSignatureSnapshot() { return pathologistSignatureSnapshot; }
    public void setPathologistSignatureSnapshot(String pathologistSignatureSnapshot) { this.pathologistSignatureSnapshot = pathologistSignatureSnapshot; }

    public String getSampleBarcode() { return sampleBarcode; }
    public void setSampleBarcode(String sampleBarcode) { this.sampleBarcode = sampleBarcode; }

    public LocalDateTime getCollectedAt() { return collectedAt; }
    public void setCollectedAt(LocalDateTime collectedAt) { this.collectedAt = collectedAt; }

    public LocalDateTime getEnteredAt() { return enteredAt; }
    public void setEnteredAt(LocalDateTime enteredAt) { this.enteredAt = enteredAt; }

    public String getEnteredBy() { return enteredBy; }
    public void setEnteredBy(String enteredBy) { this.enteredBy = enteredBy; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescriptiveFindings() { return descriptiveFindings; }
    public void setDescriptiveFindings(String descriptiveFindings) { this.descriptiveFindings = descriptiveFindings; }

    public String getDescriptiveImpression() { return descriptiveImpression; }
    public void setDescriptiveImpression(String descriptiveImpression) { this.descriptiveImpression = descriptiveImpression; }

    public String getCultureOrganism() { return cultureOrganism; }
    public void setCultureOrganism(String cultureOrganism) { this.cultureOrganism = cultureOrganism; }

    public String getCultureColonyCount() { return cultureColonyCount; }
    public void setCultureColonyCount(String cultureColonyCount) { this.cultureColonyCount = cultureColonyCount; }

    public String getSensitivityJson() { return sensitivityJson; }
    public void setSensitivityJson(String sensitivityJson) { this.sensitivityJson = sensitivityJson; }

    public String getPathologistNote() { return pathologistNote; }
    public void setPathologistNote(String pathologistNote) { this.pathologistNote = pathologistNote; }

    public boolean isChargedToIp() { return chargedToIp; }
    public void setChargedToIp(boolean chargedToIp) { this.chargedToIp = chargedToIp; }

    public Boolean getSampleRejected() { return sampleRejected; }
    public void setSampleRejected(Boolean sampleRejected) { this.sampleRejected = sampleRejected; }

    public String getSampleRejectionReason() { return sampleRejectionReason; }
    public void setSampleRejectionReason(String sampleRejectionReason) { this.sampleRejectionReason = sampleRejectionReason; }

    public LocalDateTime getSampleRejectedAt() { return sampleRejectedAt; }
    public void setSampleRejectedAt(LocalDateTime sampleRejectedAt) { this.sampleRejectedAt = sampleRejectedAt; }

    public String getSampleRejectedBy() { return sampleRejectedBy; }
    public void setSampleRejectedBy(String sampleRejectedBy) { this.sampleRejectedBy = sampleRejectedBy; }

    public Integer getRedrawCount() { return redrawCount; }
    public void setRedrawCount(Integer redrawCount) { this.redrawCount = redrawCount; }

    public String getCriticalNotifiedTo() { return criticalNotifiedTo; }
    public void setCriticalNotifiedTo(String criticalNotifiedTo) { this.criticalNotifiedTo = criticalNotifiedTo; }

    public LocalDateTime getCriticalNotifiedAt() { return criticalNotifiedAt; }
    public void setCriticalNotifiedAt(LocalDateTime criticalNotifiedAt) { this.criticalNotifiedAt = criticalNotifiedAt; }

    public String getCriticalNotifiedBy() { return criticalNotifiedBy; }
    public void setCriticalNotifiedBy(String criticalNotifiedBy) { this.criticalNotifiedBy = criticalNotifiedBy; }

    public String getCriticalNotificationNote() { return criticalNotificationNote; }
    public void setCriticalNotificationNote(String criticalNotificationNote) { this.criticalNotificationNote = criticalNotificationNote; }
}
