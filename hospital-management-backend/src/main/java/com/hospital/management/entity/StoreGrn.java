package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "store_grns",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_store_grn_no", columnNames = "grnNo")
    },
    indexes = {
        @Index(name = "idx_store_grn_date", columnList = "receivedDate"),
        @Index(name = "idx_store_grn_loc", columnList = "store_location_id")
    }
)
public class StoreGrn extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String grnNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id", foreignKey = @ForeignKey(name = "fk_store_grn_po"))
    private StorePurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_supplier_id", foreignKey = @ForeignKey(name = "fk_store_grn_store_supplier"))
    private StoreSupplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_grn_loc"))
    private StoreLocation storeLocation;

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
    private List<StoreGrnItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getGrnNo() { return grnNo; }
    public void setGrnNo(String grnNo) { this.grnNo = grnNo; }

    public StorePurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public void setPurchaseOrder(StorePurchaseOrder purchaseOrder) { this.purchaseOrder = purchaseOrder; }

    public StoreSupplier getSupplier() { return supplier; }
    public void setSupplier(StoreSupplier supplier) { this.supplier = supplier; }

    public StoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(StoreLocation storeLocation) { this.storeLocation = storeLocation; }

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

    public List<StoreGrnItem> getItems() { return items; }
    public void setItems(List<StoreGrnItem> items) { this.items = items; }
}
