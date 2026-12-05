package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_discharge_summaries",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ip_ds_code", columnNames = "summaryCode"),
        @UniqueConstraint(name = "uk_ip_ds_admission", columnNames = "ip_admission_id")
    },
    indexes = {
        @Index(name = "idx_ip_ds_ipid", columnList = "ipid"),
        @Index(name = "idx_ip_ds_status", columnList = "status")
    }
)
public class IpDischargeSummary extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String summaryCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_ds_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(length = 1000)
    private String admissionDiagnosis;

    @Column(length = 1000)
    private String finalDiagnosis;

    @Column(length = 3000)
    private String hospitalCourse;

    @Column(length = 2000)
    private String proceduresPerformed;

    @Column(length = 40)
    private String conditionOnDischarge = "STABLE";

    @Column(length = 40)
    private String dischargeType = "NORMAL";

    @Column(length = 3000)
    private String dischargeMedications;

    @Column(length = 2000)
    private String dietAndActivityAdvice;

    private LocalDate followUpDate;

    @Column(length = 1000)
    private String followUpInstructions;

    @Column(nullable = false)
    private boolean nursingCleared = false;

    @Column(length = 80)
    private String nursingClearedBy;

    private LocalDateTime nursingClearedAt;

    @Column(nullable = false)
    private boolean billingCleared = false;

    @Column(length = 80)
    private String billingClearedBy;

    private LocalDateTime billingClearedAt;

    @Column(nullable = false)
    private boolean pharmacyCleared = false;

    @Column(length = 2000)
    private String remarks;

    @Column(nullable = false, length = 24)
    private String status = "DRAFT";

    private LocalDateTime finalizedAt;

    @Column(length = 80)
    private String finalizedBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSummaryCode() { return summaryCode; }
    public void setSummaryCode(String summaryCode) { this.summaryCode = summaryCode; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getAdmissionDiagnosis() { return admissionDiagnosis; }
    public void setAdmissionDiagnosis(String admissionDiagnosis) { this.admissionDiagnosis = admissionDiagnosis; }

    public String getFinalDiagnosis() { return finalDiagnosis; }
    public void setFinalDiagnosis(String finalDiagnosis) { this.finalDiagnosis = finalDiagnosis; }

    public String getHospitalCourse() { return hospitalCourse; }
    public void setHospitalCourse(String hospitalCourse) { this.hospitalCourse = hospitalCourse; }

    public String getProceduresPerformed() { return proceduresPerformed; }
    public void setProceduresPerformed(String proceduresPerformed) { this.proceduresPerformed = proceduresPerformed; }

    public String getConditionOnDischarge() { return conditionOnDischarge; }
    public void setConditionOnDischarge(String conditionOnDischarge) { this.conditionOnDischarge = conditionOnDischarge; }

    public String getDischargeType() { return dischargeType; }
    public void setDischargeType(String dischargeType) { this.dischargeType = dischargeType; }

    public String getDischargeMedications() { return dischargeMedications; }
    public void setDischargeMedications(String dischargeMedications) { this.dischargeMedications = dischargeMedications; }

    public String getDietAndActivityAdvice() { return dietAndActivityAdvice; }
    public void setDietAndActivityAdvice(String dietAndActivityAdvice) { this.dietAndActivityAdvice = dietAndActivityAdvice; }

    public LocalDate getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }

    public String getFollowUpInstructions() { return followUpInstructions; }
    public void setFollowUpInstructions(String followUpInstructions) { this.followUpInstructions = followUpInstructions; }

    public boolean isNursingCleared() { return nursingCleared; }
    public void setNursingCleared(boolean nursingCleared) { this.nursingCleared = nursingCleared; }

    public String getNursingClearedBy() { return nursingClearedBy; }
    public void setNursingClearedBy(String nursingClearedBy) { this.nursingClearedBy = nursingClearedBy; }

    public LocalDateTime getNursingClearedAt() { return nursingClearedAt; }
    public void setNursingClearedAt(LocalDateTime nursingClearedAt) { this.nursingClearedAt = nursingClearedAt; }

    public boolean isBillingCleared() { return billingCleared; }
    public void setBillingCleared(boolean billingCleared) { this.billingCleared = billingCleared; }

    public String getBillingClearedBy() { return billingClearedBy; }
    public void setBillingClearedBy(String billingClearedBy) { this.billingClearedBy = billingClearedBy; }

    public LocalDateTime getBillingClearedAt() { return billingClearedAt; }
    public void setBillingClearedAt(LocalDateTime billingClearedAt) { this.billingClearedAt = billingClearedAt; }

    public boolean isPharmacyCleared() { return pharmacyCleared; }
    public void setPharmacyCleared(boolean pharmacyCleared) { this.pharmacyCleared = pharmacyCleared; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getFinalizedAt() { return finalizedAt; }
    public void setFinalizedAt(LocalDateTime finalizedAt) { this.finalizedAt = finalizedAt; }

    public String getFinalizedBy() { return finalizedBy; }
    public void setFinalizedBy(String finalizedBy) { this.finalizedBy = finalizedBy; }
}
