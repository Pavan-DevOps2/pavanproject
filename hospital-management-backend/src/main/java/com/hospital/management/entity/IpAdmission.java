package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_admissions",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ip_admission_ipid", columnNames = "ipid")
    },
    indexes = {
        @Index(name = "idx_ip_adm_status_admit_dt", columnList = "status, admitDateTime"),
        @Index(name = "idx_ip_adm_status_discharge_dt", columnList = "status, dischargeDateTime"),
        @Index(name = "idx_ip_adm_pmrn", columnList = "pmrn"),
        @Index(name = "idx_ip_adm_patient_status", columnList = "patient_id, status")
    }
)
public class IpAdmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, unique = true, length = 32)
    private String ipid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(nullable = false, length = 32)
    private String opid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(nullable = false)
    private LocalDateTime admitDateTime;

    private LocalDateTime dischargeDateTime;

    @Column(nullable = false, length = 24)
    private String status;

    private String unitName;

    @Column(nullable = false)
    private String specialization;

    private String subDepartment;

    @Column(nullable = false)
    private String doctor;

    @Column(nullable = false)
    private String patientType;

    @Column(nullable = false)
    private String admissionType;

    private String feeType;

    @Column(nullable = false)
    private String bedType;

    @Column(nullable = false)
    private String wardName;

    @Column(nullable = false)
    private String bedNumber;

    private String husbandName;
    private String fatherName;
    private String nextOfKin;
    private String nationality;
    private String heightCm;
    private String weightKg;
    private String maritalStatus;
    @Column(length = 20)
    private String aadharNumber;
    @Column(length = 32)
    private String abhaId;
    private Boolean mlc = false;
    @Column(length = 80)
    private String mlcNumber;

    private String mobileNumber;
    private String emergencyContact;

    @Column(length = 1000)
    private String address;

    private String area;
    private String city;
    private String state;
    private String country;

    @Column(length = 2000)
    private String remarks;

    @Column(length = 16)
    private String dataSource;

    private Long modelCaseSheetId;

    @Column(length = 500)
    private String provisionalDiagnosis;

    @Column(length = 500)
    private String drugAllergies;

    @Column(length = 500)
    private String foodAllergies;

    @Column(length = 20)
    private String fallRiskLevel = "LOW";

    @Column(length = 24)
    private String isolationPrecautions = "NONE";

    @Column(length = 20)
    private String codeStatus = "FULL";

    private Integer plannedStayDays;

    private LocalDateTime expectedDischargeAt;

    private Integer lastCaseDayApplied;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(length = 80)
    private String createdBy;

    @Column(length = 80)
    private String updatedBy;

    @PrePersist
    void beforeInsert() {
        if (admitDateTime == null) admitDateTime = LocalDateTime.now();
        if (status == null) status = "ADMITTED";
        if (dataSource == null) dataSource = "ACTUAL";
        if (createdAt == null) createdAt = LocalDateTime.now();
        String actor = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
        if (createdBy == null || createdBy.isBlank()) createdBy = actor;
        if (updatedBy == null || updatedBy.isBlank()) updatedBy = createdBy;
    }

    @PreUpdate
    void beforeUpdate() {
        updatedBy = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public LocalDateTime getAdmitDateTime() { return admitDateTime; }
    public void setAdmitDateTime(LocalDateTime admitDateTime) { this.admitDateTime = admitDateTime; }

    public LocalDateTime getDischargeDateTime() { return dischargeDateTime; }
    public void setDischargeDateTime(LocalDateTime dischargeDateTime) { this.dischargeDateTime = dischargeDateTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getSubDepartment() { return subDepartment; }
    public void setSubDepartment(String subDepartment) { this.subDepartment = subDepartment; }

    public String getDoctor() { return doctor; }
    public void setDoctor(String doctor) { this.doctor = doctor; }

    public String getPatientType() { return patientType; }
    public void setPatientType(String patientType) { this.patientType = patientType; }

    public String getAdmissionType() { return admissionType; }
    public void setAdmissionType(String admissionType) { this.admissionType = admissionType; }

    public String getFeeType() { return feeType; }
    public void setFeeType(String feeType) { this.feeType = feeType; }

    public String getBedType() { return bedType; }
    public void setBedType(String bedType) { this.bedType = bedType; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public String getHusbandName() { return husbandName; }
    public void setHusbandName(String husbandName) { this.husbandName = husbandName; }

    public String getFatherName() { return fatherName; }
    public void setFatherName(String fatherName) { this.fatherName = fatherName; }

    public String getNextOfKin() { return nextOfKin; }
    public void setNextOfKin(String nextOfKin) { this.nextOfKin = nextOfKin; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    public String getHeightCm() { return heightCm; }
    public void setHeightCm(String heightCm) { this.heightCm = heightCm; }

    public String getWeightKg() { return weightKg; }
    public void setWeightKg(String weightKg) { this.weightKg = weightKg; }

    public String getMaritalStatus() { return maritalStatus; }
    public void setMaritalStatus(String maritalStatus) { this.maritalStatus = maritalStatus; }

    public String getAadharNumber() { return aadharNumber; }
    public void setAadharNumber(String aadharNumber) { this.aadharNumber = aadharNumber; }

    public String getAbhaId() { return abhaId; }
    public void setAbhaId(String abhaId) { this.abhaId = abhaId; }

    public Boolean getMlc() { return mlc; }
    public void setMlc(Boolean mlc) { this.mlc = mlc; }

    public String getMlcNumber() { return mlcNumber; }
    public void setMlcNumber(String mlcNumber) { this.mlcNumber = mlcNumber; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getEmergencyContact() { return emergencyContact; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getDrugAllergies() { return drugAllergies; }
    public void setDrugAllergies(String drugAllergies) { this.drugAllergies = drugAllergies; }

    public String getFoodAllergies() { return foodAllergies; }
    public void setFoodAllergies(String foodAllergies) { this.foodAllergies = foodAllergies; }

    public String getFallRiskLevel() { return fallRiskLevel; }
    public void setFallRiskLevel(String fallRiskLevel) { this.fallRiskLevel = fallRiskLevel; }

    public String getIsolationPrecautions() { return isolationPrecautions; }
    public void setIsolationPrecautions(String isolationPrecautions) { this.isolationPrecautions = isolationPrecautions; }

    public String getCodeStatus() { return codeStatus; }
    public void setCodeStatus(String codeStatus) { this.codeStatus = codeStatus; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

    public Long getModelCaseSheetId() { return modelCaseSheetId; }
    public void setModelCaseSheetId(Long modelCaseSheetId) { this.modelCaseSheetId = modelCaseSheetId; }

    public String getProvisionalDiagnosis() { return provisionalDiagnosis; }
    public void setProvisionalDiagnosis(String provisionalDiagnosis) { this.provisionalDiagnosis = provisionalDiagnosis; }

    public Integer getPlannedStayDays() { return plannedStayDays; }
    public void setPlannedStayDays(Integer plannedStayDays) { this.plannedStayDays = plannedStayDays; }

    public LocalDateTime getExpectedDischargeAt() { return expectedDischargeAt; }
    public void setExpectedDischargeAt(LocalDateTime expectedDischargeAt) { this.expectedDischargeAt = expectedDischargeAt; }

    public Integer getLastCaseDayApplied() { return lastCaseDayApplied; }
    public void setLastCaseDayApplied(Integer lastCaseDayApplied) { this.lastCaseDayApplied = lastCaseDayApplied; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
