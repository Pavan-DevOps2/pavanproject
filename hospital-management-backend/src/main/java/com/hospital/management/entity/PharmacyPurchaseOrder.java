package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "pharmacy_purchase_orders",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_phm_po_no", columnNames = "poNo")
    },
    indexes = {
        @Index(name = "idx_phm_po_status", columnList = "status"),
        @Index(name = "idx_phm_po_date", columnList = "poDate")
    }
)
public class PharmacyPurchaseOrder extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 40)
    private String poNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_po_supplier"))
    private PharmacySupplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_po_loc"))
    private PharmacyStoreLocation storeLocation;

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
    private List<PharmacyPurchaseOrderItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getPoNo() { return poNo; }
    public void setPoNo(String poNo) { this.poNo = poNo; }

    public PharmacySupplier getSupplier() { return supplier; }
    public void setSupplier(PharmacySupplier supplier) { this.supplier = supplier; }

    public PharmacyStoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(PharmacyStoreLocation storeLocation) { this.storeLocation = storeLocation; }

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

    public List<PharmacyPurchaseOrderItem> getItems() { return items; }
    public void setItems(List<PharmacyPurchaseOrderItem> items) { this.items = items; }
}
