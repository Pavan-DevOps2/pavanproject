package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "store_issues",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_store_issue_no", columnNames = "issueNo")
    },
    indexes = {
        @Index(name = "idx_store_iss_from", columnList = "from_store_id, status"),
        @Index(name = "idx_store_iss_to", columnList = "to_store_id, status"),
        @Index(name = "idx_store_iss_time", columnList = "dispatchedAt")
    }
)
public class StoreIssue extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 40)
    private String issueNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indent_id", foreignKey = @ForeignKey(name = "fk_store_iss_ind"))
    private StoreIndent indent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_iss_from"))
    private StoreLocation fromStore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_iss_to"))
    private StoreLocation toStore;

    @Column(nullable = false, length = 28)
    private String issueType = "INDENT_ISSUE"; // INDENT_ISSUE | DIRECT_TRANSFER | RETURN_TO_CENTRAL

    @Column(nullable = false, length = 24)
    private String status = "IN_TRANSIT"; // IN_TRANSIT | RECEIVED | DISCREPANCY

    @Column(nullable = false)
    private LocalDateTime dispatchedAt = LocalDateTime.now();

    @Column(length = 80)
    private String dispatchedBy;

    private LocalDateTime receivedAt;

    @Column(length = 80)
    private String receivedBy;

    @Column(length = 400)
    private String remarks;

    @OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StoreIssueItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getIssueNo() { return issueNo; }
    public void setIssueNo(String issueNo) { this.issueNo = issueNo; }

    public StoreIndent getIndent() { return indent; }
    public void setIndent(StoreIndent indent) { this.indent = indent; }

    public StoreLocation getFromStore() { return fromStore; }
    public void setFromStore(StoreLocation fromStore) { this.fromStore = fromStore; }

    public StoreLocation getToStore() { return toStore; }
    public void setToStore(StoreLocation toStore) { this.toStore = toStore; }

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

    public List<StoreIssueItem> getItems() { return items; }
    public void setItems(List<StoreIssueItem> items) { this.items = items; }
}
