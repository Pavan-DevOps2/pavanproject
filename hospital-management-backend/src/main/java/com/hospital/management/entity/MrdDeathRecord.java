package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_death_records",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_death_reg_no", columnNames = "deathRegNo")
    },
    indexes = {
        @Index(name = "idx_mrd_death_pmrn", columnList = "pmrn"),
        @Index(name = "idx_mrd_death_ipid", columnList = "ipid"),
        @Index(name = "idx_mrd_death_dt", columnList = "deathDateTime")
    }
)
public class MrdDeathRecord extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String deathRegNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_death_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_mrd_death_ip_adm"))
    private IpAdmission ipAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_file_id", foreignKey = @ForeignKey(name = "fk_mrd_death_file"))
    private MrdFileRecord mrdFile;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(length = 32)
    private String ipid;

    @Column(nullable = false, length = 160)
    private String patientName;

    @Column(length = 32)
    private String ageDisplay;

    @Column(length = 16)
    private String gender;

    @Column(nullable = false)
    private LocalDateTime deathDateTime;

    @Column(nullable = false, length = 32)
    private String placeOfDeath = "IN_HOSPITAL";

    @Column(length = 100)
    private String wardName;

    @Column(nullable = false, length = 500)
    private String immediateCause;

    @Column(length = 500)
    private String antecedentCause;

    @Column(length = 500)
    private String underlyingCause;

    @Column(length = 500)
    private String otherSignificantConditions;

    @Column(length = 24)
    private String icdCauseCode;

    @Column(nullable = false, length = 32)
    private String mannerOfDeath = "NATURAL";

    @Column(nullable = false)
    private boolean mlcCase = false;

    @Column(nullable = false)
    private boolean autopsyRequired = false;

    @Column(nullable = false)
    private boolean autopsyDone = false;

    @Column(length = 120)
    private String certifyingDoctor;

    @Column(length = 120)
    private String bodyHandedOverTo;

    @Column(length = 80)
    private String bodyHandedOverRelation;

    private LocalDateTime bodyHandedOverAt;

    @Column(nullable = false)
    private boolean mccdIssued = false;

    private LocalDateTime mccdIssuedAt;

    @Column(length = 80)
    private String municipalRegNo;

    @Column(length = 1000)
    private String remarks;

    @Column(length = 16)
    private String dataSource = "ACTUAL";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDeathRegNo() { return deathRegNo; }
    public void setDeathRegNo(String deathRegNo) { this.deathRegNo = deathRegNo; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public MrdFileRecord getMrdFile() { return mrdFile; }
    public void setMrdFile(MrdFileRecord mrdFile) { this.mrdFile = mrdFile; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getAgeDisplay() { return ageDisplay; }
    public void setAgeDisplay(String ageDisplay) { this.ageDisplay = ageDisplay; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public LocalDateTime getDeathDateTime() { return deathDateTime; }
    public void setDeathDateTime(LocalDateTime deathDateTime) { this.deathDateTime = deathDateTime; }

    public String getPlaceOfDeath() { return placeOfDeath; }
    public void setPlaceOfDeath(String placeOfDeath) { this.placeOfDeath = placeOfDeath; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getImmediateCause() { return immediateCause; }
    public void setImmediateCause(String immediateCause) { this.immediateCause = immediateCause; }

    public String getAntecedentCause() { return antecedentCause; }
    public void setAntecedentCause(String antecedentCause) { this.antecedentCause = antecedentCause; }

    public String getUnderlyingCause() { return underlyingCause; }
    public void setUnderlyingCause(String underlyingCause) { this.underlyingCause = underlyingCause; }

    public String getOtherSignificantConditions() { return otherSignificantConditions; }
    public void setOtherSignificantConditions(String otherSignificantConditions) { this.otherSignificantConditions = otherSignificantConditions; }

    public String getIcdCauseCode() { return icdCauseCode; }
    public void setIcdCauseCode(String icdCauseCode) { this.icdCauseCode = icdCauseCode; }

    public String getMannerOfDeath() { return mannerOfDeath; }
    public void setMannerOfDeath(String mannerOfDeath) { this.mannerOfDeath = mannerOfDeath; }

    public boolean isMlcCase() { return mlcCase; }
    public void setMlcCase(boolean mlcCase) { this.mlcCase = mlcCase; }

    public boolean isAutopsyRequired() { return autopsyRequired; }
    public void setAutopsyRequired(boolean autopsyRequired) { this.autopsyRequired = autopsyRequired; }

    public boolean isAutopsyDone() { return autopsyDone; }
    public void setAutopsyDone(boolean autopsyDone) { this.autopsyDone = autopsyDone; }

    public String getCertifyingDoctor() { return certifyingDoctor; }
    public void setCertifyingDoctor(String certifyingDoctor) { this.certifyingDoctor = certifyingDoctor; }

    public String getBodyHandedOverTo() { return bodyHandedOverTo; }
    public void setBodyHandedOverTo(String bodyHandedOverTo) { this.bodyHandedOverTo = bodyHandedOverTo; }

    public String getBodyHandedOverRelation() { return bodyHandedOverRelation; }
    public void setBodyHandedOverRelation(String bodyHandedOverRelation) { this.bodyHandedOverRelation = bodyHandedOverRelation; }

    public LocalDateTime getBodyHandedOverAt() { return bodyHandedOverAt; }
    public void setBodyHandedOverAt(LocalDateTime bodyHandedOverAt) { this.bodyHandedOverAt = bodyHandedOverAt; }

    public boolean isMccdIssued() { return mccdIssued; }
    public void setMccdIssued(boolean mccdIssued) { this.mccdIssued = mccdIssued; }

    public LocalDateTime getMccdIssuedAt() { return mccdIssuedAt; }
    public void setMccdIssuedAt(LocalDateTime mccdIssuedAt) { this.mccdIssuedAt = mccdIssuedAt; }

    public String getMunicipalRegNo() { return municipalRegNo; }
    public void setMunicipalRegNo(String municipalRegNo) { this.municipalRegNo = municipalRegNo; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
