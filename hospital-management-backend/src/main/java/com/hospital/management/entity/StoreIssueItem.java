package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "store_issue_items",
    indexes = {
        @Index(name = "idx_store_issi_iss", columnList = "issue_id"),
        @Index(name = "idx_store_issi_item", columnList = "item_id")
    }
)
public class StoreIssueItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_issi_iss"))
    private StoreIssue issue;

    private Long indentItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_issi_item"))
    private StoreItem item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_issi_src_batch"))
    private StoreStockBatch sourceBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_batch_id", foreignKey = @ForeignKey(name = "fk_store_issi_tgt_batch"))
    private StoreStockBatch targetBatch;

    @Column(nullable = false, length = 64)
    private String batchNo;

    private LocalDate expiryDate;

    @Column(nullable = false)
    private Integer issuedQty = 0;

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

    public StoreIssue getIssue() { return issue; }
    public void setIssue(StoreIssue issue) { this.issue = issue; }

    public Long getIndentItemId() { return indentItemId; }
    public void setIndentItemId(Long indentItemId) { this.indentItemId = indentItemId; }

    public StoreItem getItem() { return item; }
    public void setItem(StoreItem item) { this.item = item; }

    public StoreStockBatch getSourceBatch() { return sourceBatch; }
    public void setSourceBatch(StoreStockBatch sourceBatch) { this.sourceBatch = sourceBatch; }

    public StoreStockBatch getTargetBatch() { return targetBatch; }
    public void setTargetBatch(StoreStockBatch targetBatch) { this.targetBatch = targetBatch; }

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
