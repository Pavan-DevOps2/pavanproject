package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "store_stock_batches",
    indexes = {
        @Index(name = "idx_store_batch_loc_item_exp", columnList = "store_location_id, item_id, expiryDate"),
        @Index(name = "idx_store_batch_item_loc", columnList = "item_id, store_location_id"),
        @Index(name = "idx_store_batch_expiry", columnList = "expiryDate"),
        @Index(name = "idx_store_batch_active", columnList = "active")
    }
)
public class StoreStockBatch extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_batch_loc"))
    private StoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_batch_item"))
    private StoreItem item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_supplier_id", foreignKey = @ForeignKey(name = "fk_store_batch_store_supplier"))
    private StoreSupplier supplier;

    @Column(length = 48)
    private String grnNo;

    private LocalDate receivedDate;

    @Column(nullable = false, length = 64)
    private String batchNo;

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

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public StoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(StoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public StoreItem getItem() { return item; }
    public void setItem(StoreItem item) { this.item = item; }

    public StoreSupplier getSupplier() { return supplier; }
    public void setSupplier(StoreSupplier supplier) { this.supplier = supplier; }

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
