package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "clinical_model_treatments",
    indexes = {
        @Index(name = "idx_cmt_sheet_day", columnList = "case_sheet_id, startDay")
    }
)
public class ModelCaseTreatment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_sheet_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cmt_sheet"))
    private ClinicalModelCaseSheet caseSheet;

    @Column(nullable = false, length = 24)
    private String treatmentType = "MEDICATION"; // MEDICATION | SERVICE_PROCEDURE

    @Column(length = 180)
    private String drugName;

    @Column(length = 60)
    private String dose;

    @Column(length = 24)
    private String route = "ORAL";

    @Column(length = 24)
    private String frequency = "BD";

    @Column(length = 120)
    private String scheduleTimes;

    @Column(nullable = false)
    private int durationDays = 3;

    private Long serviceId;

    @Column(length = 180)
    private String serviceNameSnapshot;

    @Column(nullable = false)
    private int startDay = 1;

    @Column(nullable = false)
    private boolean dailyRepeat = false;

    @Column(nullable = false)
    private int quantity = 1;

    @Column(length = 800)
    private String instructions;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ClinicalModelCaseSheet getCaseSheet() { return caseSheet; }
    public void setCaseSheet(ClinicalModelCaseSheet caseSheet) { this.caseSheet = caseSheet; }

    public String getTreatmentType() { return treatmentType; }
    public void setTreatmentType(String treatmentType) { this.treatmentType = treatmentType; }

    public String getDrugName() { return drugName; }
    public void setDrugName(String drugName) { this.drugName = drugName; }

    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }

    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getScheduleTimes() { return scheduleTimes; }
    public void setScheduleTimes(String scheduleTimes) { this.scheduleTimes = scheduleTimes; }

    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }

    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }

    public String getServiceNameSnapshot() { return serviceNameSnapshot; }
    public void setServiceNameSnapshot(String serviceNameSnapshot) { this.serviceNameSnapshot = serviceNameSnapshot; }

    public int getStartDay() { return startDay; }
    public void setStartDay(int startDay) { this.startDay = startDay; }

    public boolean isDailyRepeat() { return dailyRepeat; }
    public void setDailyRepeat(boolean dailyRepeat) { this.dailyRepeat = dailyRepeat; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
}
