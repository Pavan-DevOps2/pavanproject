package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "pharmacy_issues",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_pharm_issue_no", columnNames = "issueNo")
    },
    indexes = {
        @Index(name = "idx_pharm_iss_from", columnList = "from_store_id"),
        @Index(name = "idx_pharm_iss_to", columnList = "to_store_id"),
        @Index(name = "idx_pharm_iss_status", columnList = "status")
    }
)
public class PharmacyIssue extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String issueNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indent_id", foreignKey = @ForeignKey(name = "fk_pharm_iss_ind"))
    private PharmacyIndent indent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_iss_from"))
    private PharmacyStoreLocation fromStore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_iss_to"))
    private PharmacyStoreLocation toStore;

    @Column(nullable = false, length = 24)
    private String issueType = "INDENT_ISSUE"; // INDENT_ISSUE | DIRECT_TRANSFER | RETURN_TO_PHARMACY

    @Column(nullable = false, length = 24)
    private String status = "IN_TRANSIT"; // IN_TRANSIT | RECEIVED | DISCREPANCY

    @Column(nullable = false)
    private LocalDateTime dispatchedAt = LocalDateTime.now();

    @Column(nullable = false, length = 80)
    private String dispatchedBy;

    private LocalDateTime receivedAt;

    @Column(length = 80)
    private String receivedBy;

    @Column(length = 400)
    private String remarks;

    @OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PharmacyIssueItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIssueNo() { return issueNo; }
    public void setIssueNo(String issueNo) { this.issueNo = issueNo; }

    public PharmacyIndent getIndent() { return indent; }
    public void setIndent(PharmacyIndent indent) { this.indent = indent; }

    public PharmacyStoreLocation getFromStore() { return fromStore; }
    public void setFromStore(PharmacyStoreLocation fromStore) { this.fromStore = fromStore; }

    public PharmacyStoreLocation getToStore() { return toStore; }
    public void setToStore(PharmacyStoreLocation toStore) { this.toStore = toStore; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }

    public String getDispatchedBy() { return dispatchedBy; }
    public void setDispatchedBy(String dispatchedBy) { this.dispatchedBy = dispatchedBy; }

    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }

    public String getReceivedBy() { return receivedBy; }
    public void setReceivedBy(String receivedBy) { this.receivedBy = receivedBy; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public List<PharmacyIssueItem> getItems() { return items; }
    public void setItems(List<PharmacyIssueItem> items) { this.items = items; }
}
