package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "pharmacy_grns",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_phm_grn_no", columnNames = "grnNo")
    },
    indexes = {
        @Index(name = "idx_phm_grn_date", columnList = "receivedDate"),
        @Index(name = "idx_phm_grn_loc", columnList = "store_location_id")
    }
)
public class PharmacyGrn extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String grnNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id", foreignKey = @ForeignKey(name = "fk_phm_grn_po"))
    private PharmacyPurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", foreignKey = @ForeignKey(name = "fk_phm_grn_supplier"))
    private PharmacySupplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_grn_loc"))
    private PharmacyStoreLocation storeLocation;

    @Column(length = 48)
    private String invoiceNo;

    private LocalDate invoiceDate;

    @Column(nullable = false)
    private LocalDate receivedDate = LocalDate.now();

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal gstAmount = BigDecimal.ZERO;

    @Column(length = 400)
    private String remarks;

    @Column(length = 180)
    private String invoiceFileName;

    @Column(length = 80)
    private String invoiceFileType;

    private Long invoiceFileSize;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String invoiceFileData;

    @OneToMany(mappedBy = "grn", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PharmacyGrnItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getGrnNo() { return grnNo; }
    public void setGrnNo(String grnNo) { this.grnNo = grnNo; }

    public PharmacyPurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public void setPurchaseOrder(PharmacyPurchaseOrder purchaseOrder) { this.purchaseOrder = purchaseOrder; }

    public PharmacySupplier getSupplier() { return supplier; }
    public void setSupplier(PharmacySupplier supplier) { this.supplier = supplier; }

    public PharmacyStoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(PharmacyStoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public String getInvoiceNo() { return invoiceNo; }
    public void setInvoiceNo(String invoiceNo) { this.invoiceNo = invoiceNo; }

    public LocalDate getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(LocalDate invoiceDate) { this.invoiceDate = invoiceDate; }

    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public BigDecimal getGstAmount() { return gstAmount; }
    public void setGstAmount(BigDecimal gstAmount) { this.gstAmount = gstAmount; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getInvoiceFileName() { return invoiceFileName; }
    public void setInvoiceFileName(String invoiceFileName) { this.invoiceFileName = invoiceFileName; }

    public String getInvoiceFileType() { return invoiceFileType; }
    public void setInvoiceFileType(String invoiceFileType) { this.invoiceFileType = invoiceFileType; }

    public Long getInvoiceFileSize() { return invoiceFileSize; }
    public void setInvoiceFileSize(Long invoiceFileSize) { this.invoiceFileSize = invoiceFileSize; }

    public String getInvoiceFileData() { return invoiceFileData; }
    public void setInvoiceFileData(String invoiceFileData) { this.invoiceFileData = invoiceFileData; }

    public List<PharmacyGrnItem> getItems() { return items; }
    public void setItems(List<PharmacyGrnItem> items) { this.items = items; }
}
