package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "clinical_model_day_notes",
    indexes = {
        @Index(name = "idx_cmdn_sheet_day", columnList = "case_sheet_id, dayNumber")
    }
)
public class ModelCaseDayNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_sheet_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cmdn_sheet"))
    private ClinicalModelCaseSheet caseSheet;

    @Column(nullable = false)
    private int dayNumber = 1;

    @Column(nullable = false, length = 24)
    private String roundType = "MORNING";

    @Column(nullable = false, length = 20)
    private String severityFlag = "STABLE";

    @Column(length = 1500)
    private String doctorSubjective;

    @Column(length = 1500)
    private String doctorObjective;

    @Column(length = 1500)
    private String doctorAssessment;

    @Column(length = 2000)
    private String doctorPlanAndAdvice;

    @Column(length = 2000)
    private String doctorMedicationsSummary;

    @Column(nullable = false, length = 20)
    private String nursingShift = "MORNING";

    @Column(length = 1000)
    private String nursingShiftNote;

    @Column(length = 200)
    private String nursingTaskTitle;

    @Column(length = 32)
    private String nursingTaskCategory = "CARE";

    @Column(length = 1000)
    private String nursingTaskInstructions;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ClinicalModelCaseSheet getCaseSheet() { return caseSheet; }
    public void setCaseSheet(ClinicalModelCaseSheet caseSheet) { this.caseSheet = caseSheet; }

    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }

    public String getRoundType() { return roundType; }
    public void setRoundType(String roundType) { this.roundType = roundType; }

    public String getSeverityFlag() { return severityFlag; }
    public void setSeverityFlag(String severityFlag) { this.severityFlag = severityFlag; }

    public String getDoctorSubjective() { return doctorSubjective; }
    public void setDoctorSubjective(String doctorSubjective) { this.doctorSubjective = doctorSubjective; }

    public String getDoctorObjective() { return doctorObjective; }
    public void setDoctorObjective(String doctorObjective) { this.doctorObjective = doctorObjective; }

    public String getDoctorAssessment() { return doctorAssessment; }
    public void setDoctorAssessment(String doctorAssessment) { this.doctorAssessment = doctorAssessment; }

    public String getDoctorPlanAndAdvice() { return doctorPlanAndAdvice; }
    public void setDoctorPlanAndAdvice(String doctorPlanAndAdvice) { this.doctorPlanAndAdvice = doctorPlanAndAdvice; }

    public String getDoctorMedicationsSummary() { return doctorMedicationsSummary; }
    public void setDoctorMedicationsSummary(String doctorMedicationsSummary) { this.doctorMedicationsSummary = doctorMedicationsSummary; }

    public String getNursingShift() { return nursingShift; }
    public void setNursingShift(String nursingShift) { this.nursingShift = nursingShift; }

    public String getNursingShiftNote() { return nursingShiftNote; }
    public void setNursingShiftNote(String nursingShiftNote) { this.nursingShiftNote = nursingShiftNote; }

    public String getNursingTaskTitle() { return nursingTaskTitle; }
    public void setNursingTaskTitle(String nursingTaskTitle) { this.nursingTaskTitle = nursingTaskTitle; }

    public String getNursingTaskCategory() { return nursingTaskCategory; }
    public void setNursingTaskCategory(String nursingTaskCategory) { this.nursingTaskCategory = nursingTaskCategory; }

    public String getNursingTaskInstructions() { return nursingTaskInstructions; }
    public void setNursingTaskInstructions(String nursingTaskInstructions) { this.nursingTaskInstructions = nursingTaskInstructions; }
}
