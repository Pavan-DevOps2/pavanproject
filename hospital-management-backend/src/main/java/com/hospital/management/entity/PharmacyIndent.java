package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "pharmacy_indents",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_pharm_indent_no", columnNames = "indentNo")
    },
    indexes = {
        @Index(name = "idx_pharm_ind_req", columnList = "requesting_store_id"),
        @Index(name = "idx_pharm_ind_sup", columnList = "supplying_store_id"),
        @Index(name = "idx_pharm_ind_status", columnList = "status")
    }
)
public class PharmacyIndent extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String indentNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requesting_store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_ind_req"))
    private PharmacyStoreLocation requestingStore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplying_store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_ind_sup"))
    private PharmacyStoreLocation supplyingStore;

    @Column(nullable = false, length = 16)
    private String priority = "ROUTINE"; // ROUTINE | URGENT | EMERGENCY

    @Column(nullable = false, length = 24)
    private String indentType = "REPLENISHMENT"; // REPLENISHMENT | PATIENT_EMERGENCY

    @Column(length = 32)
    private String ipid;

    @Column(nullable = false, length = 24)
    private String status = "SUBMITTED"; // SUBMITTED | APPROVED | PARTIAL_ISSUED | ISSUED | RECEIVED | REJECTED | CANCELLED

    @Column(nullable = false, length = 80)
    private String requestedBy;

    @Column(nullable = false)
    private LocalDateTime requestedAt = LocalDateTime.now();

    @Column(length = 80)
    private String approvedBy;

    private LocalDateTime approvedAt;

    @Column(length = 400)
    private String remarks;

    @OneToMany(mappedBy = "indent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PharmacyIndentItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIndentNo() { return indentNo; }
    public void setIndentNo(String indentNo) { this.indentNo = indentNo; }

    public PharmacyStoreLocation getRequestingStore() { return requestingStore; }
    public void setRequestingStore(PharmacyStoreLocation requestingStore) { this.requestingStore = requestingStore; }

    public PharmacyStoreLocation getSupplyingStore() { return supplyingStore; }
    public void setSupplyingStore(PharmacyStoreLocation supplyingStore) { this.supplyingStore = supplyingStore; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getIndentType() { return indentType; }
    public void setIndentType(String indentType) { this.indentType = indentType; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }

    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public List<PharmacyIndentItem> getItems() { return items; }
    public void setItems(List<PharmacyIndentItem> items) { this.items = items; }
}
