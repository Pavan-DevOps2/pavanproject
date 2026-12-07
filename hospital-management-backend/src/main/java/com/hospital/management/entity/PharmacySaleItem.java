package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "pharmacy_sale_item",
    indexes = {
        @Index(name = "idx_phm_sale_item_sale", columnList = "pharmacy_sale_id"),
        @Index(name = "idx_phm_sale_item_med", columnList = "medicine_id")
    }
)
public class PharmacySaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pharmacy_sale_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_sale_item_sale"))
    private PharmacySale sale;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_sale_item_med"))
    private MedicineMaster medicine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_sale_item_batch"))
    private MedicineStockBatch batch;

    @Column(nullable = false, length = 160)
    private String medicineName;

    @Column(nullable = false, length = 64)
    private String batchNo;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private Integer returnedQty = 0;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal = BigDecimal.ZERO;

    private Long billedIpChargeId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PharmacySale getSale() { return sale; }
    public void setSale(PharmacySale sale) { this.sale = sale; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public MedicineStockBatch getBatch() { return batch; }
    public void setBatch(MedicineStockBatch batch) { this.batch = batch; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Integer getReturnedQty() { return returnedQty; }
    public void setReturnedQty(Integer returnedQty) { this.returnedQty = returnedQty; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }

    public Long getBilledIpChargeId() { return billedIpChargeId; }
    public void setBilledIpChargeId(Long billedIpChargeId) { this.billedIpChargeId = billedIpChargeId; }
}
