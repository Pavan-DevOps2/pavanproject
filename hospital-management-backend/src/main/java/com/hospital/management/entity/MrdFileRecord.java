package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_file_records",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_file_number", columnNames = "mrdFileNumber"),
        @UniqueConstraint(name = "uk_mrd_file_ip_admission", columnNames = "ip_admission_id"),
        @UniqueConstraint(name = "uk_mrd_file_op_consult", columnNames = "op_consultation_id")
    },
    indexes = {
        @Index(name = "idx_mrd_file_status", columnList = "status"),
        @Index(name = "idx_mrd_file_pmrn", columnList = "pmrn"),
        @Index(name = "idx_mrd_file_ipid", columnList = "ipid"),
        @Index(name = "idx_mrd_file_opid", columnList = "opid"),
        @Index(name = "idx_mrd_file_mlc", columnList = "mlcFlag"),
        @Index(name = "idx_mrd_file_movement", columnList = "currentMovementStatus")
    }
)
public class MrdFileRecord extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, unique = true, length = 32)
    private String mrdFileNumber;

    @Column(nullable = false, length = 12)
    private String encounterType = "IP";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_file_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_mrd_file_ip_adm"))
    private IpAdmission ipAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "op_consultation_id", foreignKey = @ForeignKey(name = "fk_mrd_file_op_consult"))
    private OpConsultation opConsultation;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(length = 32)
    private String ipid;

    @Column(length = 32)
    private String opid;

    @Column(nullable = false, length = 160)
    private String patientName;

    @Column(length = 120)
    private String department;

    @Column(length = 120)
    private String doctorName;

    private LocalDate admitOrVisitDate;

    private LocalDate dischargeDate;

    @Column(nullable = false, length = 24)
    private String status = "RECEIVED";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rack_location_id", foreignKey = @ForeignKey(name = "fk_mrd_file_rack"))
    private MrdRackLocation rackLocation;

    @Column(length = 40)
    private String shelfCode;

    @Column(length = 40)
    private String boxNumber;

    @Column(nullable = false)
    private boolean mlcFlag = false;

    @Column(length = 80)
    private String mlcNumber;

    @Column(nullable = false)
    private boolean legalHold = false;

    @Column(nullable = false)
    private Integer retentionYears = 7;

    private LocalDate retentionUntil;

    private LocalDateTime receivedAt;

    @Column(length = 80)
    private String receivedBy;

    private LocalDateTime codedAt;

    @Column(length = 80)
    private String codedBy;

    private LocalDateTime archivedAt;

    @Column(length = 80)
    private String archivedBy;

    @Column(nullable = false)
    private int openDeficiencyCount = 0;

    @Column(nullable = false, length = 24)
    private String currentMovementStatus = "IN_MRD";

    @Column(length = 1000)
    private String remarks;

    @Column(length = 16)
    private String dataSource = "ACTUAL";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getMrdFileNumber() { return mrdFileNumber; }
    public void setMrdFileNumber(String mrdFileNumber) { this.mrdFileNumber = mrdFileNumber; }

    public String getEncounterType() { return encounterType; }
    public void setEncounterType(String encounterType) { this.encounterType = encounterType; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public OpConsultation getOpConsultation() { return opConsultation; }
    public void setOpConsultation(OpConsultation opConsultation) { this.opConsultation = opConsultation; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public LocalDate getAdmitOrVisitDate() { return admitOrVisitDate; }
    public void setAdmitOrVisitDate(LocalDate admitOrVisitDate) { this.admitOrVisitDate = admitOrVisitDate; }

    public LocalDate getDischargeDate() { return dischargeDate; }
    public void setDischargeDate(LocalDate dischargeDate) { this.dischargeDate = dischargeDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public MrdRackLocation getRackLocation() { return rackLocation; }
    public void setRackLocation(MrdRackLocation rackLocation) { this.rackLocation = rackLocation; }

    public String getShelfCode() { return shelfCode; }
    public void setShelfCode(String shelfCode) { this.shelfCode = shelfCode; }

    public String getBoxNumber() { return boxNumber; }
    public void setBoxNumber(String boxNumber) { this.boxNumber = boxNumber; }

    public boolean isMlcFlag() { return mlcFlag; }
    public void setMlcFlag(boolean mlcFlag) { this.mlcFlag = mlcFlag; }

    public String getMlcNumber() { return mlcNumber; }
    public void setMlcNumber(String mlcNumber) { this.mlcNumber = mlcNumber; }

    public boolean isLegalHold() { return legalHold; }
    public void setLegalHold(boolean legalHold) { this.legalHold = legalHold; }

    public Integer getRetentionYears() { return retentionYears; }
    public void setRetentionYears(Integer retentionYears) { this.retentionYears = retentionYears; }

    public LocalDate getRetentionUntil() { return retentionUntil; }
    public void setRetentionUntil(LocalDate retentionUntil) { this.retentionUntil = retentionUntil; }

    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }

    public String getReceivedBy() { return receivedBy; }
    public void setReceivedBy(String receivedBy) { this.receivedBy = receivedBy; }

    public LocalDateTime getCodedAt() { return codedAt; }
    public void setCodedAt(LocalDateTime codedAt) { this.codedAt = codedAt; }

    public String getCodedBy() { return codedBy; }
    public void setCodedBy(String codedBy) { this.codedBy = codedBy; }

    public LocalDateTime getArchivedAt() { return archivedAt; }
    public void setArchivedAt(LocalDateTime archivedAt) { this.archivedAt = archivedAt; }

    public String getArchivedBy() { return archivedBy; }
    public void setArchivedBy(String archivedBy) { this.archivedBy = archivedBy; }

    public int getOpenDeficiencyCount() { return openDeficiencyCount; }
    public void setOpenDeficiencyCount(int openDeficiencyCount) { this.openDeficiencyCount = openDeficiencyCount; }

    public String getCurrentMovementStatus() { return currentMovementStatus; }
    public void setCurrentMovementStatus(String currentMovementStatus) { this.currentMovementStatus = currentMovementStatus; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
