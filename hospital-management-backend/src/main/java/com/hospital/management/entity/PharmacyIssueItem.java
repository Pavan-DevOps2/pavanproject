package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "pharmacy_issue_items",
    indexes = {
        @Index(name = "idx_pharm_issi_iss", columnList = "issue_id")
    }
)
public class PharmacyIssueItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_issi_iss"))
    private PharmacyIssue issue;

    private Long indentItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_issi_med"))
    private MedicineMaster medicine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_issi_src_batch"))
    private MedicineStockBatch sourceBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_batch_id", foreignKey = @ForeignKey(name = "fk_pharm_issi_tgt_batch"))
    private MedicineStockBatch targetBatch;

    @Column(nullable = false, length = 64)
    private String batchNo;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private Integer issuedQty;

    @Column(nullable = false)
    private Integer receivedQty = 0;

    @Column(nullable = false)
    private Integer discrepancyQty = 0;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal purchaseRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal mrp = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal saleRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent = BigDecimal.ZERO;

    @Column(length = 240)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PharmacyIssue getIssue() { return issue; }
    public void setIssue(PharmacyIssue issue) { this.issue = issue; }

    public Long getIndentItemId() { return indentItemId; }
    public void setIndentItemId(Long indentItemId) { this.indentItemId = indentItemId; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public MedicineStockBatch getSourceBatch() { return sourceBatch; }
    public void setSourceBatch(MedicineStockBatch sourceBatch) { this.sourceBatch = sourceBatch; }

    public MedicineStockBatch getTargetBatch() { return targetBatch; }
    public void setTargetBatch(MedicineStockBatch targetBatch) { this.targetBatch = targetBatch; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public Integer getIssuedQty() { return issuedQty; }
    public void setIssuedQty(Integer issuedQty) { this.issuedQty = issuedQty; }

    public Integer getReceivedQty() { return receivedQty; }
    public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }

    public Integer getDiscrepancyQty() { return discrepancyQty; }
    public void setDiscrepancyQty(Integer discrepancyQty) { this.discrepancyQty = discrepancyQty; }

    public BigDecimal getPurchaseRate() { return purchaseRate; }
    public void setPurchaseRate(BigDecimal purchaseRate) { this.purchaseRate = purchaseRate; }

    public BigDecimal getMrp() { return mrp; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp; }

    public BigDecimal getSaleRate() { return saleRate; }
    public void setSaleRate(BigDecimal saleRate) { this.saleRate = saleRate; }

    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
