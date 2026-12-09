package com.hospital.management.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "clinical_model_case_sheets",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_cmcs_code", columnNames = "caseSheetCode")
    },
    indexes = {
        @Index(name = "idx_cmcs_spec_active", columnList = "specialization, active"),
        @Index(name = "idx_cmcs_diag", columnList = "diagnosisName")
    }
)
public class ClinicalModelCaseSheet extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String caseSheetCode;

    @Column(nullable = false, length = 240)
    private String diagnosisName;

    @Column(length = 32)
    private String icdCode;

    @Column(nullable = false, length = 120)
    private String specialization;

    @Column(nullable = false, length = 24)
    private String admissionType = "NORMAL";

    @Column(nullable = false)
    private boolean active = true;

    // ---- Admission Eligibility (Gender & Age Range) ----

    @Column(nullable = false)
    private boolean maleAllowed = true;

    @Column(nullable = false)
    private Integer maleMinAge = 0;

    @Column(nullable = false)
    private Integer maleMaxAge = 120;

    @Column(nullable = false)
    private boolean femaleAllowed = true;

    @Column(nullable = false)
    private Integer femaleMinAge = 0;

    @Column(nullable = false)
    private Integer femaleMaxAge = 120;

    // ---- Hospitalization Stay Range (Days) ----

    @Column(nullable = false)
    private Integer minStayDays = 2;

    @Column(nullable = false)
    private Integer maxStayDays = 5;

    // ---- Nursing Care Plan, Diet & Vitals Profile ----

    @Column(length = 500)
    private String nursingDiagnosis;

    @Column(length = 1000)
    private String nursingExpectedGoal;

    @Column(length = 2000)
    private String nursingInterventions;

    @Column(nullable = false, length = 40)
    private String defaultDietType = "NORMAL";

    @Column(precision = 5, scale = 1)
    private BigDecimal tempMinF = new BigDecimal("97.6");

    @Column(precision = 5, scale = 1)
    private BigDecimal tempMaxF = new BigDecimal("99.4");

    private Integer pulseMin = 70;
    private Integer pulseMax = 96;
    private Integer bpSysMin = 110;
    private Integer bpSysMax = 132;
    private Integer bpDiaMin = 70;
    private Integer bpDiaMax = 86;
    private Integer spo2Min = 96;
    private Integer spo2Max = 99;
    private Integer respRateMin = 16;
    private Integer respRateMax = 20;

    // ---- Discharge Summary Template ----

    @Column(length = 1000)
    private String finalDiagnosis;

    @Column(length = 3000)
    private String hospitalCourseTemplate;

    @Column(length = 2000)
    private String proceduresPerformedSummary;

    @Column(length = 40)
    private String conditionOnDischarge = "IMPROVED";

    @Column(length = 3000)
    private String dischargeMedicationsText;

    @Column(length = 2000)
    private String dietAndActivityAdvice;

    @Column(length = 1000)
    private String followUpInstructions;

    private Integer followUpDays = 7;

    @OneToMany(mappedBy = "caseSheet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber ASC, id ASC")
    @Fetch(FetchMode.SUBSELECT)
    private List<ModelCaseDayNote> dayNotes = new ArrayList<>();

    @OneToMany(mappedBy = "caseSheet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber ASC, id ASC")
    @Fetch(FetchMode.SUBSELECT)
    private List<ModelCaseInvestigation> investigations = new ArrayList<>();

    @OneToMany(mappedBy = "caseSheet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDay ASC, id ASC")
    @Fetch(FetchMode.SUBSELECT)
    private List<ModelCaseTreatment> treatments = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCaseSheetCode() { return caseSheetCode; }
    public void setCaseSheetCode(String caseSheetCode) { this.caseSheetCode = caseSheetCode; }

    public String getDiagnosisName() { return diagnosisName; }
    public void setDiagnosisName(String diagnosisName) { this.diagnosisName = diagnosisName; }

    public String getIcdCode() { return icdCode; }
    public void setIcdCode(String icdCode) { this.icdCode = icdCode; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getAdmissionType() { return admissionType; }
    public void setAdmissionType(String admissionType) { this.admissionType = admissionType; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public boolean isMaleAllowed() { return maleAllowed; }
    public void setMaleAllowed(boolean maleAllowed) { this.maleAllowed = maleAllowed; }

    public Integer getMaleMinAge() { return maleMinAge; }
    public void setMaleMinAge(Integer maleMinAge) { this.maleMinAge = maleMinAge; }

    public Integer getMaleMaxAge() { return maleMaxAge; }
    public void setMaleMaxAge(Integer maleMaxAge) { this.maleMaxAge = maleMaxAge; }

    public boolean isFemaleAllowed() { return femaleAllowed; }
    public void setFemaleAllowed(boolean femaleAllowed) { this.femaleAllowed = femaleAllowed; }

    public Integer getFemaleMinAge() { return femaleMinAge; }
    public void setFemaleMinAge(Integer femaleMinAge) { this.femaleMinAge = femaleMinAge; }

    public Integer getFemaleMaxAge() { return femaleMaxAge; }
    public void setFemaleMaxAge(Integer femaleMaxAge) { this.femaleMaxAge = femaleMaxAge; }

    public Integer getMinStayDays() { return minStayDays; }
    public void setMinStayDays(Integer minStayDays) { this.minStayDays = minStayDays; }

    public Integer getMaxStayDays() { return maxStayDays; }
    public void setMaxStayDays(Integer maxStayDays) { this.maxStayDays = maxStayDays; }

    public String getNursingDiagnosis() { return nursingDiagnosis; }
    public void setNursingDiagnosis(String nursingDiagnosis) { this.nursingDiagnosis = nursingDiagnosis; }

    public String getNursingExpectedGoal() { return nursingExpectedGoal; }
    public void setNursingExpectedGoal(String nursingExpectedGoal) { this.nursingExpectedGoal = nursingExpectedGoal; }

    public String getNursingInterventions() { return nursingInterventions; }
    public void setNursingInterventions(String nursingInterventions) { this.nursingInterventions = nursingInterventions; }

    public String getDefaultDietType() { return defaultDietType; }
    public void setDefaultDietType(String defaultDietType) { this.defaultDietType = defaultDietType; }

    public BigDecimal getTempMinF() { return tempMinF; }
    public void setTempMinF(BigDecimal tempMinF) { this.tempMinF = tempMinF; }

    public BigDecimal getTempMaxF() { return tempMaxF; }
    public void setTempMaxF(BigDecimal tempMaxF) { this.tempMaxF = tempMaxF; }

    public Integer getPulseMin() { return pulseMin; }
    public void setPulseMin(Integer pulseMin) { this.pulseMin = pulseMin; }

    public Integer getPulseMax() { return pulseMax; }
    public void setPulseMax(Integer pulseMax) { this.pulseMax = pulseMax; }

    public Integer getBpSysMin() { return bpSysMin; }
    public void setBpSysMin(Integer bpSysMin) { this.bpSysMin = bpSysMin; }

    public Integer getBpSysMax() { return bpSysMax; }
    public void setBpSysMax(Integer bpSysMax) { this.bpSysMax = bpSysMax; }

    public Integer getBpDiaMin() { return bpDiaMin; }
    public void setBpDiaMin(Integer bpDiaMin) { this.bpDiaMin = bpDiaMin; }

    public Integer getBpDiaMax() { return bpDiaMax; }
    public void setBpDiaMax(Integer bpDiaMax) { this.bpDiaMax = bpDiaMax; }

    public Integer getSpo2Min() { return spo2Min; }
    public void setSpo2Min(Integer spo2Min) { this.spo2Min = spo2Min; }

    public Integer getSpo2Max() { return spo2Max; }
    public void setSpo2Max(Integer spo2Max) { this.spo2Max = spo2Max; }

    public Integer getRespRateMin() { return respRateMin; }
    public void setRespRateMin(Integer respRateMin) { this.respRateMin = respRateMin; }

    public Integer getRespRateMax() { return respRateMax; }
    public void setRespRateMax(Integer respRateMax) { this.respRateMax = respRateMax; }

    public String getFinalDiagnosis() { return finalDiagnosis; }
    public void setFinalDiagnosis(String finalDiagnosis) { this.finalDiagnosis = finalDiagnosis; }

    public String getHospitalCourseTemplate() { return hospitalCourseTemplate; }
    public void setHospitalCourseTemplate(String hospitalCourseTemplate) { this.hospitalCourseTemplate = hospitalCourseTemplate; }

    public String getProceduresPerformedSummary() { return proceduresPerformedSummary; }
    public void setProceduresPerformedSummary(String proceduresPerformedSummary) { this.proceduresPerformedSummary = proceduresPerformedSummary; }

    public String getConditionOnDischarge() { return conditionOnDischarge; }
    public void setConditionOnDischarge(String conditionOnDischarge) { this.conditionOnDischarge = conditionOnDischarge; }

    public String getDischargeMedicationsText() { return dischargeMedicationsText; }
    public void setDischargeMedicationsText(String dischargeMedicationsText) { this.dischargeMedicationsText = dischargeMedicationsText; }

    public String getDietAndActivityAdvice() { return dietAndActivityAdvice; }
    public void setDietAndActivityAdvice(String dietAndActivityAdvice) { this.dietAndActivityAdvice = dietAndActivityAdvice; }

    public String getFollowUpInstructions() { return followUpInstructions; }
    public void setFollowUpInstructions(String followUpInstructions) { this.followUpInstructions = followUpInstructions; }

    public Integer getFollowUpDays() { return followUpDays; }
    public void setFollowUpDays(Integer followUpDays) { this.followUpDays = followUpDays; }

    public List<ModelCaseDayNote> getDayNotes() { return dayNotes; }
    public void setDayNotes(List<ModelCaseDayNote> dayNotes) { this.dayNotes = dayNotes; }

    public List<ModelCaseInvestigation> getInvestigations() { return investigations; }
    public void setInvestigations(List<ModelCaseInvestigation> investigations) { this.investigations = investigations; }

    public List<ModelCaseTreatment> getTreatments() { return treatments; }
    public void setTreatments(List<ModelCaseTreatment> treatments) { this.treatments = treatments; }
}
