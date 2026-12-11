package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "store_purchase_orders",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_store_po_no", columnNames = "poNo")
    },
    indexes = {
        @Index(name = "idx_store_po_status", columnList = "status"),
        @Index(name = "idx_store_po_date", columnList = "poDate")
    }
)
public class StorePurchaseOrder extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 40)
    private String poNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_supplier_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_po_store_supplier"))
    private StoreSupplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_po_loc"))
    private StoreLocation storeLocation;

    @Column(nullable = false)
    private LocalDate poDate = LocalDate.now();

    private LocalDate expectedDate;

    @Column(nullable = false, length = 24)
    private String status = "APPROVED"; // DRAFT | APPROVED | PARTIAL_RECEIVED | RECEIVED | CANCELLED

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal gstAmount = BigDecimal.ZERO;

    @Column(length = 400)
    private String remarks;

    @Column(length = 80)
    private String approvedBy;

    private LocalDateTime approvedAt;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StorePurchaseOrderItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getPoNo() { return poNo; }
    public void setPoNo(String poNo) { this.poNo = poNo; }

    public StoreSupplier getSupplier() { return supplier; }
    public void setSupplier(StoreSupplier supplier) { this.supplier = supplier; }

    public StoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(StoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public LocalDate getPoDate() { return poDate; }
    public void setPoDate(LocalDate poDate) { this.poDate = poDate; }

    public LocalDate getExpectedDate() { return expectedDate; }
    public void setExpectedDate(LocalDate expectedDate) { this.expectedDate = expectedDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public BigDecimal getGstAmount() { return gstAmount; }
    public void setGstAmount(BigDecimal gstAmount) { this.gstAmount = gstAmount; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public List<StorePurchaseOrderItem> getItems() { return items; }
    public void setItems(List<StorePurchaseOrderItem> items) { this.items = items; }
}
