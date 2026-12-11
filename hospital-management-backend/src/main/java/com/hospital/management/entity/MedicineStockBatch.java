package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "medicine_stock_batch",
    indexes = {
        @Index(name = "idx_med_batch_med_exp", columnList = "medicine_id, expiryDate"),
        @Index(name = "idx_med_batch_loc_med", columnList = "store_location_id, medicine_id"),
        @Index(name = "idx_med_batch_expiry", columnList = "expiryDate"),
        @Index(name = "idx_med_batch_active", columnList = "active")
    }
)
public class MedicineStockBatch extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_med_batch_medicine"))
    private MedicineMaster medicine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_location_id", foreignKey = @ForeignKey(name = "fk_med_batch_store_loc"))
    private PharmacyStoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", foreignKey = @ForeignKey(name = "fk_med_batch_supplier"))
    private PharmacySupplier supplier;

    @Column(length = 48)
    private String invoiceNo;

    @Column(length = 40)
    private String grnNo;

    private LocalDate receivedDate;

    @Column(nullable = false, length = 64)
    private String batchNo;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private Integer receivedQty = 0;

    @Column(nullable = false)
    private Integer availableQty = 0;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal purchaseRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal mrp = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal saleRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public PharmacyStoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(PharmacyStoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public PharmacySupplier getSupplier() { return supplier; }
    public void setSupplier(PharmacySupplier supplier) { this.supplier = supplier; }

    public String getInvoiceNo() { return invoiceNo; }
    public void setInvoiceNo(String invoiceNo) { this.invoiceNo = invoiceNo; }

    public String getGrnNo() { return grnNo; }
    public void setGrnNo(String grnNo) { this.grnNo = grnNo; }

    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public Integer getReceivedQty() { return receivedQty; }
    public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }

    public Integer getAvailableQty() { return availableQty; }
    public void setAvailableQty(Integer availableQty) { this.availableQty = availableQty; }

    public BigDecimal getPurchaseRate() { return purchaseRate; }
    public void setPurchaseRate(BigDecimal purchaseRate) { this.purchaseRate = purchaseRate; }

    public BigDecimal getMrp() { return mrp; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp; }

    public BigDecimal getSaleRate() { return saleRate; }
    public void setSaleRate(BigDecimal saleRate) { this.saleRate = saleRate; }

    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
