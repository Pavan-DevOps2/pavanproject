package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ot_pac_assessment",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_pac_case", columnNames = "surgery_case_id")
    }
)
public class OtPacAssessment extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgery_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_pac_case"))
    private OtSurgeryCase surgeryCase;

    @Column(nullable = false, length = 16)
    private String asaGrade = "ASA_I"; // ASA_I .. ASA_VI, ASA_I_E .. ASA_III_E

    @Column(nullable = false, length = 8)
    private String mallampatiGrade = "I"; // I | II | III | IV

    @Column(length = 24)
    private String weightKg;

    @Column(length = 24)
    private String heightCm;

    private Integer bpSystolic;

    private Integer bpDiastolic;

    private Integer pulseBpm;

    private Integer spo2Pct;

    private Integer respiratoryRate;

    @Column(length = 400)
    private String airwayNotes;

    @Column(length = 500)
    private String comorbidities;

    @Column(length = 500)
    private String currentMedications;

    @Column(nullable = false)
    private boolean allergiesVerified = false;

    @Column(length = 400)
    private String allergyDetails;

    private Integer npoHours = 8;

    @Column(length = 40)
    private String plannedAnesthesia = "GA";

    @Column(length = 500)
    private String preMedicationOrders;

    @Column(nullable = false, length = 24)
    private String fitnessStatus = "PENDING"; // PENDING | FIT | FIT_WITH_HIGH_RISK | DEFERRED | UNFIT

    @Column(length = 600)
    private String highRiskNotes;

    @Column(length = 120)
    private String assessedBy;

    private LocalDateTime assessedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OtSurgeryCase getSurgeryCase() { return surgeryCase; }
    public void setSurgeryCase(OtSurgeryCase surgeryCase) { this.surgeryCase = surgeryCase; }

    public String getAsaGrade() { return asaGrade; }
    public void setAsaGrade(String asaGrade) { this.asaGrade = asaGrade; }

    public String getMallampatiGrade() { return mallampatiGrade; }
    public void setMallampatiGrade(String mallampatiGrade) { this.mallampatiGrade = mallampatiGrade; }

    public String getWeightKg() { return weightKg; }
    public void setWeightKg(String weightKg) { this.weightKg = weightKg; }

    public String getHeightCm() { return heightCm; }
    public void setHeightCm(String heightCm) { this.heightCm = heightCm; }

    public Integer getBpSystolic() { return bpSystolic; }
    public void setBpSystolic(Integer bpSystolic) { this.bpSystolic = bpSystolic; }

    public Integer getBpDiastolic() { return bpDiastolic; }
    public void setBpDiastolic(Integer bpDiastolic) { this.bpDiastolic = bpDiastolic; }

    public Integer getPulseBpm() { return pulseBpm; }
    public void setPulseBpm(Integer pulseBpm) { this.pulseBpm = pulseBpm; }

    public Integer getSpo2Pct() { return spo2Pct; }
    public void setSpo2Pct(Integer spo2Pct) { this.spo2Pct = spo2Pct; }

    public Integer getRespiratoryRate() { return respiratoryRate; }
    public void setRespiratoryRate(Integer respiratoryRate) { this.respiratoryRate = respiratoryRate; }

    public String getAirwayNotes() { return airwayNotes; }
    public void setAirwayNotes(String airwayNotes) { this.airwayNotes = airwayNotes; }

    public String getComorbidities() { return comorbidities; }
    public void setComorbidities(String comorbidities) { this.comorbidities = comorbidities; }

    public String getCurrentMedications() { return currentMedications; }
    public void setCurrentMedications(String currentMedications) { this.currentMedications = currentMedications; }

    public boolean isAllergiesVerified() { return allergiesVerified; }
    public void setAllergiesVerified(boolean allergiesVerified) { this.allergiesVerified = allergiesVerified; }

    public String getAllergyDetails() { return allergyDetails; }
    public void setAllergyDetails(String allergyDetails) { this.allergyDetails = allergyDetails; }

    public Integer getNpoHours() { return npoHours; }
    public void setNpoHours(Integer npoHours) { this.npoHours = npoHours; }

    public String getPlannedAnesthesia() { return plannedAnesthesia; }
    public void setPlannedAnesthesia(String plannedAnesthesia) { this.plannedAnesthesia = plannedAnesthesia; }

    public String getPreMedicationOrders() { return preMedicationOrders; }
    public void setPreMedicationOrders(String preMedicationOrders) { this.preMedicationOrders = preMedicationOrders; }

    public String getFitnessStatus() { return fitnessStatus; }
    public void setFitnessStatus(String fitnessStatus) { this.fitnessStatus = fitnessStatus; }

    public String getHighRiskNotes() { return highRiskNotes; }
    public void setHighRiskNotes(String highRiskNotes) { this.highRiskNotes = highRiskNotes; }

    public String getAssessedBy() { return assessedBy; }
    public void setAssessedBy(String assessedBy) { this.assessedBy = assessedBy; }

    public LocalDateTime getAssessedAt() { return assessedAt; }
    public void setAssessedAt(LocalDateTime assessedAt) { this.assessedAt = assessedAt; }
}
