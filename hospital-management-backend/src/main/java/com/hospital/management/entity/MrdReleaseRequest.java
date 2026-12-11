package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_release_requests",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_roi_req_no", columnNames = "requestNo")
    },
    indexes = {
        @Index(name = "idx_mrd_roi_pmrn", columnList = "pmrn"),
        @Index(name = "idx_mrd_roi_status", columnList = "status")
    }
)
public class MrdReleaseRequest extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String requestNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_roi_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_file_id", foreignKey = @ForeignKey(name = "fk_mrd_roi_file"))
    private MrdFileRecord mrdFile;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(length = 32)
    private String ipid;

    @Column(length = 32)
    private String opid;

    @Column(nullable = false, length = 160)
    private String patientName;

    @Column(nullable = false, length = 40)
    private String requestType = "DUPLICATE_DISCHARGE_SUMMARY";

    @Column(nullable = false, length = 160)
    private String requesterName;

    @Column(nullable = false, length = 32)
    private String requesterType = "PATIENT";

    @Column(length = 60)
    private String requesterContact;

    @Column(length = 32)
    private String idProofType;

    @Column(length = 64)
    private String idProofNumber;

    @Column(length = 500)
    private String purpose;

    @Column(nullable = false)
    private boolean consentVerified = true;

    @Column(nullable = false, length = 24)
    private String status = "REQUESTED";

    @Column(precision = 10, scale = 2)
    private BigDecimal feeAmount = BigDecimal.ZERO;

    @Column(length = 60)
    private String receiptRef;

    @Column(length = 80)
    private String approvedBy;

    private LocalDateTime approvedAt;

    @Column(length = 80)
    private String dispatchedBy;

    private LocalDateTime dispatchedAt;

    @Column(length = 1000)
    private String remarks;

    @Column(length = 16)
    private String dataSource = "ACTUAL";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRequestNo() { return requestNo; }
    public void setRequestNo(String requestNo) { this.requestNo = requestNo; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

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

    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }

    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }

    public String getRequesterType() { return requesterType; }
    public void setRequesterType(String requesterType) { this.requesterType = requesterType; }

    public String getRequesterContact() { return requesterContact; }
    public void setRequesterContact(String requesterContact) { this.requesterContact = requesterContact; }

    public String getIdProofType() { return idProofType; }
    public void setIdProofType(String idProofType) { this.idProofType = idProofType; }

    public String getIdProofNumber() { return idProofNumber; }
    public void setIdProofNumber(String idProofNumber) { this.idProofNumber = idProofNumber; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public boolean isConsentVerified() { return consentVerified; }
    public void setConsentVerified(boolean consentVerified) { this.consentVerified = consentVerified; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getFeeAmount() { return feeAmount; }
    public void setFeeAmount(BigDecimal feeAmount) { this.feeAmount = feeAmount; }

    public String getReceiptRef() { return receiptRef; }
    public void setReceiptRef(String receiptRef) { this.receiptRef = receiptRef; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getDispatchedBy() { return dispatchedBy; }
    public void setDispatchedBy(String dispatchedBy) { this.dispatchedBy = dispatchedBy; }

    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
