package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_issues",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_issue_code", columnNames = "issueCode")
    },
    indexes = {
        @Index(name = "idx_bb_issue_req", columnList = "request_id"),
        @Index(name = "idx_bb_issue_unit", columnList = "component_unit_id"),
        @Index(name = "idx_bb_issue_status", columnList = "issueStatus")
    }
)
public class BbBloodIssue extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String issueCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_issue_req"))
    private BbBloodRequest bloodRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "component_unit_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_issue_unit"))
    private BbComponentUnit componentUnit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crossmatch_id", foreignKey = @ForeignKey(name = "fk_bb_issue_xm"))
    private BbCrossmatch crossmatch;

    @Column(nullable = false)
    private LocalDateTime issueDateTime;

    @Column(length = 80)
    private String issuedBy;

    @Column(length = 80)
    private String receivedBy;

    @Column(nullable = false, length = 24)
    private String issueStatus = "ISSUED";

    private boolean postToBilling = true;
    private Long billingServiceId;
    private Long billedChargeId;
    private boolean chargeCancelled = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIssueCode() { return issueCode; }
    public void setIssueCode(String issueCode) { this.issueCode = issueCode; }

    public BbBloodRequest getBloodRequest() { return bloodRequest; }
    public void setBloodRequest(BbBloodRequest bloodRequest) { this.bloodRequest = bloodRequest; }

    public BbComponentUnit getComponentUnit() { return componentUnit; }
    public void setComponentUnit(BbComponentUnit componentUnit) { this.componentUnit = componentUnit; }

    public BbCrossmatch getCrossmatch() { return crossmatch; }
    public void setCrossmatch(BbCrossmatch crossmatch) { this.crossmatch = crossmatch; }

    public LocalDateTime getIssueDateTime() { return issueDateTime; }
    public void setIssueDateTime(LocalDateTime issueDateTime) { this.issueDateTime = issueDateTime; }

    public String getIssuedBy() { return issuedBy; }
    public void setIssuedBy(String issuedBy) { this.issuedBy = issuedBy; }

    public String getReceivedBy() { return receivedBy; }
    public void setReceivedBy(String receivedBy) { this.receivedBy = receivedBy; }

    public String getIssueStatus() { return issueStatus; }
    public void setIssueStatus(String issueStatus) { this.issueStatus = issueStatus; }

    public boolean isPostToBilling() { return postToBilling; }
    public void setPostToBilling(boolean postToBilling) { this.postToBilling = postToBilling; }

    public Long getBillingServiceId() { return billingServiceId; }
    public void setBillingServiceId(Long billingServiceId) { this.billingServiceId = billingServiceId; }

    public Long getBilledChargeId() { return billedChargeId; }
    public void setBilledChargeId(Long billedChargeId) { this.billedChargeId = billedChargeId; }

    public boolean isChargeCancelled() { return chargeCancelled; }
    public void setChargeCancelled(boolean chargeCancelled) { this.chargeCancelled = chargeCancelled; }
}
