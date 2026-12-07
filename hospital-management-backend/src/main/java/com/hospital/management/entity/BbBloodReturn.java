package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_returns",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_ret_code", columnNames = "returnCode")
    },
    indexes = {
        @Index(name = "idx_bb_ret_issue", columnList = "issue_id")
    }
)
public class BbBloodReturn extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String returnCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_ret_issue"))
    private BbBloodIssue bloodIssue;

    @Column(nullable = false)
    private LocalDateTime returnDateTime;

    @Column(length = 80)
    private String returnedBy;

    @Column(length = 80)
    private String receivedBy;

    @Column(length = 40)
    private String reasonForReturn = "UNUSED";

    @Column(length = 24)
    private String bagSealCondition = "INTACT";

    @Column(length = 200)
    private String storageTempEvidence;

    @Column(length = 200)
    private String transportConditions;

    @Column(length = 500)
    private String returnRemarks;

    @Column(nullable = false, length = 32)
    private String assessmentDecision = "QUARANTINE";

    private boolean chargeCancelled = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReturnCode() { return returnCode; }
    public void setReturnCode(String returnCode) { this.returnCode = returnCode; }

    public BbBloodIssue getBloodIssue() { return bloodIssue; }
    public void setBloodIssue(BbBloodIssue bloodIssue) { this.bloodIssue = bloodIssue; }

    public LocalDateTime getReturnDateTime() { return returnDateTime; }
    public void setReturnDateTime(LocalDateTime returnDateTime) { this.returnDateTime = returnDateTime; }

    public String getReturnedBy() { return returnedBy; }
    public void setReturnedBy(String returnedBy) { this.returnedBy = returnedBy; }

    public String getReceivedBy() { return receivedBy; }
    public void setReceivedBy(String receivedBy) { this.receivedBy = receivedBy; }

    public String getReasonForReturn() { return reasonForReturn; }
    public void setReasonForReturn(String reasonForReturn) { this.reasonForReturn = reasonForReturn; }

    public String getBagSealCondition() { return bagSealCondition; }
    public void setBagSealCondition(String bagSealCondition) { this.bagSealCondition = bagSealCondition; }

    public String getStorageTempEvidence() { return storageTempEvidence; }
    public void setStorageTempEvidence(String storageTempEvidence) { this.storageTempEvidence = storageTempEvidence; }

    public String getTransportConditions() { return transportConditions; }
    public void setTransportConditions(String transportConditions) { this.transportConditions = transportConditions; }

    public String getReturnRemarks() { return returnRemarks; }
    public void setReturnRemarks(String returnRemarks) { this.returnRemarks = returnRemarks; }

    public String getAssessmentDecision() { return assessmentDecision; }
    public void setAssessmentDecision(String assessmentDecision) { this.assessmentDecision = assessmentDecision; }

    public boolean isChargeCancelled() { return chargeCancelled; }
    public void setChargeCancelled(boolean chargeCancelled) { this.chargeCancelled = chargeCancelled; }
}
