package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_patient_requests",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_req_code", columnNames = "requestCode")
    },
    indexes = {
        @Index(name = "idx_bb_req_pmrn", columnList = "pmrn"),
        @Index(name = "idx_bb_req_ipid", columnList = "ipid"),
        @Index(name = "idx_bb_req_status", columnList = "status")
    }
)
public class BbBloodRequest extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String requestCode;

    @Column(nullable = false)
    private LocalDateTime requestDateTime;

    @Column(nullable = false, length = 16)
    private String patientScope = "IP";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", foreignKey = @ForeignKey(name = "fk_bb_req_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_bb_req_admission"))
    private IpAdmission ipAdmission;

    @Column(length = 32)
    private String pmrn;

    @Column(length = 32)
    private String opid;

    @Column(length = 32)
    private String ipid;

    @Column(nullable = false, length = 160)
    private String patientName;

    private Integer age;

    @Column(length = 16)
    private String gender;

    @Column(length = 80)
    private String wardOrDepartment;

    @Column(length = 32)
    private String bedNumber;

    @Column(length = 120)
    private String consultantDoctor;

    @Column(length = 400)
    private String diagnosis;

    @Column(nullable = false, length = 8)
    private String patientBloodGroup;

    @Column(nullable = false, length = 24)
    private String componentRequired;

    @Column(nullable = false)
    private Integer unitsRequested = 1;

    @Column(nullable = false)
    private Integer unitsIssued = 0;

    private LocalDateTime requiredDateTime;

    @Column(nullable = false, length = 20)
    private String priority = "ROUTINE";

    @Column(length = 300)
    private String indication;

    @Column(length = 300)
    private String specialRequirements;

    @Column(length = 80)
    private String requestedBy;

    // Sample Acceptance / Rejection tracking
    @Column(length = 48)
    private String sampleId;

    private LocalDateTime sampleCollectionDate;
    private LocalDateTime sampleReceivedDate;

    @Column(length = 80)
    private String sampleReceivedBy;

    @Column(length = 32)
    private String sampleType = "EDTA";

    private boolean labelVerified = false;
    private boolean patientIdVerified = false;

    @Column(length = 32)
    private String sampleCondition = "ACCEPTABLE";

    private Integer sampleVolumeMl;

    @Column(length = 80)
    private String collectionStaff;

    @Column(length = 32)
    private String sampleDecision = "PENDING";

    @Column(nullable = false, length = 24)
    private String status = "REQUESTED";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRequestCode() { return requestCode; }
    public void setRequestCode(String requestCode) { this.requestCode = requestCode; }

    public LocalDateTime getRequestDateTime() { return requestDateTime; }
    public void setRequestDateTime(LocalDateTime requestDateTime) { this.requestDateTime = requestDateTime; }

    public String getPatientScope() { return patientScope; }
    public void setPatientScope(String patientScope) { this.patientScope = patientScope; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getWardOrDepartment() { return wardOrDepartment; }
    public void setWardOrDepartment(String wardOrDepartment) { this.wardOrDepartment = wardOrDepartment; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public String getConsultantDoctor() { return consultantDoctor; }
    public void setConsultantDoctor(String consultantDoctor) { this.consultantDoctor = consultantDoctor; }

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public String getPatientBloodGroup() { return patientBloodGroup; }
    public void setPatientBloodGroup(String patientBloodGroup) { this.patientBloodGroup = patientBloodGroup; }

    public String getComponentRequired() { return componentRequired; }
    public void setComponentRequired(String componentRequired) { this.componentRequired = componentRequired; }

    public Integer getUnitsRequested() { return unitsRequested; }
    public void setUnitsRequested(Integer unitsRequested) { this.unitsRequested = unitsRequested; }

    public Integer getUnitsIssued() { return unitsIssued; }
    public void setUnitsIssued(Integer unitsIssued) { this.unitsIssued = unitsIssued; }

    public LocalDateTime getRequiredDateTime() { return requiredDateTime; }
    public void setRequiredDateTime(LocalDateTime requiredDateTime) { this.requiredDateTime = requiredDateTime; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getIndication() { return indication; }
    public void setIndication(String indication) { this.indication = indication; }

    public String getSpecialRequirements() { return specialRequirements; }
    public void setSpecialRequirements(String specialRequirements) { this.specialRequirements = specialRequirements; }

    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }

    public String getSampleId() { return sampleId; }
    public void setSampleId(String sampleId) { this.sampleId = sampleId; }

    public LocalDateTime getSampleCollectionDate() { return sampleCollectionDate; }
    public void setSampleCollectionDate(LocalDateTime sampleCollectionDate) { this.sampleCollectionDate = sampleCollectionDate; }

    public LocalDateTime getSampleReceivedDate() { return sampleReceivedDate; }
    public void setSampleReceivedDate(LocalDateTime sampleReceivedDate) { this.sampleReceivedDate = sampleReceivedDate; }

    public String getSampleReceivedBy() { return sampleReceivedBy; }
    public void setSampleReceivedBy(String sampleReceivedBy) { this.sampleReceivedBy = sampleReceivedBy; }

    public String getSampleType() { return sampleType; }
    public void setSampleType(String sampleType) { this.sampleType = sampleType; }

    public boolean isLabelVerified() { return labelVerified; }
    public void setLabelVerified(boolean labelVerified) { this.labelVerified = labelVerified; }

    public boolean isPatientIdVerified() { return patientIdVerified; }
    public void setPatientIdVerified(boolean patientIdVerified) { this.patientIdVerified = patientIdVerified; }

    public String getSampleCondition() { return sampleCondition; }
    public void setSampleCondition(String sampleCondition) { this.sampleCondition = sampleCondition; }

    public Integer getSampleVolumeMl() { return sampleVolumeMl; }
    public void setSampleVolumeMl(Integer sampleVolumeMl) { this.sampleVolumeMl = sampleVolumeMl; }

    public String getCollectionStaff() { return collectionStaff; }
    public void setCollectionStaff(String collectionStaff) { this.collectionStaff = collectionStaff; }

    public String getSampleDecision() { return sampleDecision; }
    public void setSampleDecision(String sampleDecision) { this.sampleDecision = sampleDecision; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
