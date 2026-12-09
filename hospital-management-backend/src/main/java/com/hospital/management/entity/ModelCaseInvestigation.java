package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "clinical_model_investigations",
    indexes = {
        @Index(name = "idx_cmi_sheet_day", columnList = "case_sheet_id, dayNumber")
    }
)
public class ModelCaseInvestigation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_sheet_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cmi_sheet"))
    private ClinicalModelCaseSheet caseSheet;

    @Column(nullable = false, length = 16)
    private String category = "LAB"; // LAB | RADIOLOGY

    private Long labTestId;

    private Long radiologyStudyId;

    @Column(length = 40)
    private String itemCodeSnapshot;

    @Column(length = 180)
    private String itemNameSnapshot;

    @Column(nullable = false)
    private int dayNumber = 1;

    @Column(nullable = false, length = 16)
    private String priority = "ROUTINE";

    @Column(length = 500)
    private String clinicalIndication;

    @Column(nullable = false)
    private boolean mandatory = true;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String resultValuesJson;

    @Column(length = 2000)
    private String descriptiveFindings;

    @Column(length = 1000)
    private String descriptiveImpression;

    @Column(length = 200)
    private String cultureOrganism;

    @Column(length = 200)
    private String cultureColonyCount;

    @Column(length = 1000)
    private String pathologistNote;

    @Column(length = 32)
    private String bloodComponentType;

    @Column(length = 16)
    private String bloodGroup;

    private Integer bloodUnits;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ClinicalModelCaseSheet getCaseSheet() { return caseSheet; }
    public void setCaseSheet(ClinicalModelCaseSheet caseSheet) { this.caseSheet = caseSheet; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Long getLabTestId() { return labTestId; }
    public void setLabTestId(Long labTestId) { this.labTestId = labTestId; }

    public Long getRadiologyStudyId() { return radiologyStudyId; }
    public void setRadiologyStudyId(Long radiologyStudyId) { this.radiologyStudyId = radiologyStudyId; }

    public String getItemCodeSnapshot() { return itemCodeSnapshot; }
    public void setItemCodeSnapshot(String itemCodeSnapshot) { this.itemCodeSnapshot = itemCodeSnapshot; }

    public String getItemNameSnapshot() { return itemNameSnapshot; }
    public void setItemNameSnapshot(String itemNameSnapshot) { this.itemNameSnapshot = itemNameSnapshot; }

    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getClinicalIndication() { return clinicalIndication; }
    public void setClinicalIndication(String clinicalIndication) { this.clinicalIndication = clinicalIndication; }

    public boolean isMandatory() { return mandatory; }
    public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }

    public String getResultValuesJson() { return resultValuesJson; }
    public void setResultValuesJson(String resultValuesJson) { this.resultValuesJson = resultValuesJson; }

    public String getDescriptiveFindings() { return descriptiveFindings; }
    public void setDescriptiveFindings(String descriptiveFindings) { this.descriptiveFindings = descriptiveFindings; }

    public String getDescriptiveImpression() { return descriptiveImpression; }
    public void setDescriptiveImpression(String descriptiveImpression) { this.descriptiveImpression = descriptiveImpression; }

    public String getCultureOrganism() { return cultureOrganism; }
    public void setCultureOrganism(String cultureOrganism) { this.cultureOrganism = cultureOrganism; }

    public String getCultureColonyCount() { return cultureColonyCount; }
    public void setCultureColonyCount(String cultureColonyCount) { this.cultureColonyCount = cultureColonyCount; }

    public String getPathologistNote() { return pathologistNote; }
    public void setPathologistNote(String pathologistNote) { this.pathologistNote = pathologistNote; }

    public String getBloodComponentType() { return bloodComponentType; }
    public void setBloodComponentType(String bloodComponentType) { this.bloodComponentType = bloodComponentType; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public Integer getBloodUnits() { return bloodUnits; }
    public void setBloodUnits(Integer bloodUnits) { this.bloodUnits = bloodUnits; }
}
