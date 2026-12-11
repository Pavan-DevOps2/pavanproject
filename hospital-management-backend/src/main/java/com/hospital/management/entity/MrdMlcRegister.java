package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_mlc_registers",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_mlc_reg_no", columnNames = "mlcRegisterNo")
    },
    indexes = {
        @Index(name = "idx_mrd_mlc_pmrn", columnList = "pmrn"),
        @Index(name = "idx_mrd_mlc_status", columnList = "status"),
        @Index(name = "idx_mrd_mlc_incident_dt", columnList = "incidentDateTime")
    }
)
public class MrdMlcRegister extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String mlcRegisterNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_mlc_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_mrd_mlc_ip_adm"))
    private IpAdmission ipAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "op_consultation_id", foreignKey = @ForeignKey(name = "fk_mrd_mlc_op_consult"))
    private OpConsultation opConsultation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_file_id", foreignKey = @ForeignKey(name = "fk_mrd_mlc_file"))
    private MrdFileRecord mrdFile;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(length = 32)
    private String ipid;

    @Column(length = 32)
    private String opid;

    @Column(nullable = false, length = 160)
    private String patientName;

    @Column(length = 80)
    private String mlcNumber;

    @Column(nullable = false, length = 32)
    private String caseCategory = "RTA";

    private LocalDateTime incidentDateTime;

    @Column(length = 250)
    private String incidentPlace;

    @Column(length = 120)
    private String broughtBy;

    @Column(length = 80)
    private String broughtByRelation;

    @Column(length = 160)
    private String policeStation;

    @Column(length = 80)
    private String firNumber;

    @Column(length = 120)
    private String constableName;

    @Column(length = 60)
    private String constableBadge;

    @Column(nullable = false)
    private boolean intimationSent = false;

    private LocalDateTime intimationSentAt;

    @Column(length = 120)
    private String intimationAckBy;

    @Column(length = 2000)
    private String injurySummary;

    @Column(length = 1000)
    private String opinionGiven;

    @Column(length = 120)
    private String examiningDoctor;

    @Column(nullable = false)
    private boolean woundCertificateIssued = false;

    private LocalDateTime woundCertificateIssuedAt;

    @Column(nullable = false, length = 24)
    private String status = "OPEN";

    @Column(length = 1000)
    private String remarks;

    @Column(length = 16)
    private String dataSource = "ACTUAL";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMlcRegisterNo() { return mlcRegisterNo; }
    public void setMlcRegisterNo(String mlcRegisterNo) { this.mlcRegisterNo = mlcRegisterNo; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public OpConsultation getOpConsultation() { return opConsultation; }
    public void setOpConsultation(OpConsultation opConsultation) { this.opConsultation = opConsultation; }

    public MrdFileRecord getMrdFile() { return mrdFile; }
    public void setMrdFile(MrdFileRecord mrdFile) { this.mrdFile = mrdFile; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getMlcNumber() { return mlcNumber; }
    public void setMlcNumber(String mlcNumber) { this.mlcNumber = mlcNumber; }

    public String getCaseCategory() { return caseCategory; }
    public void setCaseCategory(String caseCategory) { this.caseCategory = caseCategory; }

    public LocalDateTime getIncidentDateTime() { return incidentDateTime; }
    public void setIncidentDateTime(LocalDateTime incidentDateTime) { this.incidentDateTime = incidentDateTime; }

    public String getIncidentPlace() { return incidentPlace; }
    public void setIncidentPlace(String incidentPlace) { this.incidentPlace = incidentPlace; }

    public String getBroughtBy() { return broughtBy; }
    public void setBroughtBy(String broughtBy) { this.broughtBy = broughtBy; }

    public String getBroughtByRelation() { return broughtByRelation; }
    public void setBroughtByRelation(String broughtByRelation) { this.broughtByRelation = broughtByRelation; }

    public String getPoliceStation() { return policeStation; }
    public void setPoliceStation(String policeStation) { this.policeStation = policeStation; }

    public String getFirNumber() { return firNumber; }
    public void setFirNumber(String firNumber) { this.firNumber = firNumber; }

    public String getConstableName() { return constableName; }
    public void setConstableName(String constableName) { this.constableName = constableName; }

    public String getConstableBadge() { return constableBadge; }
    public void setConstableBadge(String constableBadge) { this.constableBadge = constableBadge; }

    public boolean isIntimationSent() { return intimationSent; }
    public void setIntimationSent(boolean intimationSent) { this.intimationSent = intimationSent; }

    public LocalDateTime getIntimationSentAt() { return intimationSentAt; }
    public void setIntimationSentAt(LocalDateTime intimationSentAt) { this.intimationSentAt = intimationSentAt; }

    public String getIntimationAckBy() { return intimationAckBy; }
    public void setIntimationAckBy(String intimationAckBy) { this.intimationAckBy = intimationAckBy; }

    public String getInjurySummary() { return injurySummary; }
    public void setInjurySummary(String injurySummary) { this.injurySummary = injurySummary; }

    public String getOpinionGiven() { return opinionGiven; }
    public void setOpinionGiven(String opinionGiven) { this.opinionGiven = opinionGiven; }

    public String getExaminingDoctor() { return examiningDoctor; }
    public void setExaminingDoctor(String examiningDoctor) { this.examiningDoctor = examiningDoctor; }

    public boolean isWoundCertificateIssued() { return woundCertificateIssued; }
    public void setWoundCertificateIssued(boolean woundCertificateIssued) { this.woundCertificateIssued = woundCertificateIssued; }

    public LocalDateTime getWoundCertificateIssuedAt() { return woundCertificateIssuedAt; }
    public void setWoundCertificateIssuedAt(LocalDateTime woundCertificateIssuedAt) { this.woundCertificateIssuedAt = woundCertificateIssuedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
