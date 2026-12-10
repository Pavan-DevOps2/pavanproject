package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "op_clinical_consultations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_op_clinical_opid", columnNames = "opid"),
        @UniqueConstraint(name = "uk_op_clinical_consult", columnNames = "op_consultation_id")
    },
    indexes = {
        @Index(name = "idx_op_clin_status", columnList = "consultationStatus"),
        @Index(name = "idx_op_clin_advised", columnList = "admissionAdvised")
    }
)
public class OpClinicalConsultation extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "op_consultation_id", nullable = false, foreignKey = @ForeignKey(name = "fk_op_clin_consultation"))
    private OpConsultation opConsultation;

    @Column(nullable = false, unique = true, length = 32)
    private String opid;

    @Column(length = 1500)
    private String chiefComplaints;

    @Column(length = 2000)
    private String historyOfPresentIllness;

    @Column(length = 1500)
    private String pastHistory;

    @Column(length = 500)
    private String allergies;

    private Integer bpSystolic;
    private Integer bpDiastolic;
    private Integer pulseBpm;

    @Column(precision = 5, scale = 1)
    private BigDecimal tempF;

    private Integer spo2Pct;

    @Column(precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(precision = 6, scale = 2)
    private BigDecimal heightCm;

    @Column(length = 2000)
    private String examinationFindings;

    @Column(length = 1000)
    private String provisionalDiagnosis;

    @Column(length = 40)
    private String icdCode;

    @Column(length = 2000)
    private String clinicalAdvice;

    private LocalDate followUpDate;

    @Column(nullable = false)
    private boolean admissionAdvised = false;

    @Column(length = 1000)
    private String admissionAdviceNotes;

    @Column(nullable = false, length = 24)
    private String consultationStatus = "WAITING";

    private LocalDateTime completedAt;

    @Column(length = 80)
    private String completedBy;

    @Column(length = 500)
    private String lastEditReason;

    private LocalDateTime lastEditedAt;

    @Column(length = 80)
    private String lastEditedBy;

    @OneToMany(mappedBy = "clinicalConsultation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OpPrescriptionItem> prescriptions = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OpConsultation getOpConsultation() { return opConsultation; }
    public void setOpConsultation(OpConsultation opConsultation) { this.opConsultation = opConsultation; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public String getChiefComplaints() { return chiefComplaints; }
    public void setChiefComplaints(String chiefComplaints) { this.chiefComplaints = chiefComplaints; }

    public String getHistoryOfPresentIllness() { return historyOfPresentIllness; }
    public void setHistoryOfPresentIllness(String historyOfPresentIllness) { this.historyOfPresentIllness = historyOfPresentIllness; }

    public String getPastHistory() { return pastHistory; }
    public void setPastHistory(String pastHistory) { this.pastHistory = pastHistory; }

    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }

    public Integer getBpSystolic() { return bpSystolic; }
    public void setBpSystolic(Integer bpSystolic) { this.bpSystolic = bpSystolic; }

    public Integer getBpDiastolic() { return bpDiastolic; }
    public void setBpDiastolic(Integer bpDiastolic) { this.bpDiastolic = bpDiastolic; }

    public Integer getPulseBpm() { return pulseBpm; }
    public void setPulseBpm(Integer pulseBpm) { this.pulseBpm = pulseBpm; }

    public BigDecimal getTempF() { return tempF; }
    public void setTempF(BigDecimal tempF) { this.tempF = tempF; }

    public Integer getSpo2Pct() { return spo2Pct; }
    public void setSpo2Pct(Integer spo2Pct) { this.spo2Pct = spo2Pct; }

    public BigDecimal getWeightKg() { return weightKg; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }

    public BigDecimal getHeightCm() { return heightCm; }
    public void setHeightCm(BigDecimal heightCm) { this.heightCm = heightCm; }

    public String getExaminationFindings() { return examinationFindings; }
    public void setExaminationFindings(String examinationFindings) { this.examinationFindings = examinationFindings; }

    public String getProvisionalDiagnosis() { return provisionalDiagnosis; }
    public void setProvisionalDiagnosis(String provisionalDiagnosis) { this.provisionalDiagnosis = provisionalDiagnosis; }

    public String getIcdCode() { return icdCode; }
    public void setIcdCode(String icdCode) { this.icdCode = icdCode; }

    public String getClinicalAdvice() { return clinicalAdvice; }
    public void setClinicalAdvice(String clinicalAdvice) { this.clinicalAdvice = clinicalAdvice; }

    public LocalDate getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }

    public boolean isAdmissionAdvised() { return admissionAdvised; }
    public void setAdmissionAdvised(boolean admissionAdvised) { this.admissionAdvised = admissionAdvised; }

    public String getAdmissionAdviceNotes() { return admissionAdviceNotes; }
    public void setAdmissionAdviceNotes(String admissionAdviceNotes) { this.admissionAdviceNotes = admissionAdviceNotes; }

    public String getConsultationStatus() { return consultationStatus; }
    public void setConsultationStatus(String consultationStatus) { this.consultationStatus = consultationStatus; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getCompletedBy() { return completedBy; }
    public void setCompletedBy(String completedBy) { this.completedBy = completedBy; }

    public String getLastEditReason() { return lastEditReason; }
    public void setLastEditReason(String lastEditReason) { this.lastEditReason = lastEditReason; }

    public LocalDateTime getLastEditedAt() { return lastEditedAt; }
    public void setLastEditedAt(LocalDateTime lastEditedAt) { this.lastEditedAt = lastEditedAt; }

    public String getLastEditedBy() { return lastEditedBy; }
    public void setLastEditedBy(String lastEditedBy) { this.lastEditedBy = lastEditedBy; }

    public List<OpPrescriptionItem> getPrescriptions() { return prescriptions; }
    public void setPrescriptions(List<OpPrescriptionItem> prescriptions) { this.prescriptions = prescriptions; }
}
