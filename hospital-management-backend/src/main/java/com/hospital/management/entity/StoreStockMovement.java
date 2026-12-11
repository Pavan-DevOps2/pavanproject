package com.hospital.management.entity;

import com.hospital.management.security.SecurityUtils;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "store_stock_movements",
    indexes = {
        @Index(name = "idx_store_mov_loc_time", columnList = "store_location_id, movedAt"),
        @Index(name = "idx_store_mov_item_time", columnList = "item_id, movedAt"),
        @Index(name = "idx_store_mov_batch", columnList = "batch_id"),
        @Index(name = "idx_store_mov_ref", columnList = "referenceCode")
    }
)
public class StoreStockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_mov_loc"))
    private StoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_mov_item"))
    private StoreItem item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_mov_batch"))
    private StoreStockBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counterparty_store_id", foreignKey = @ForeignKey(name = "fk_store_mov_counterparty"))
    private StoreLocation counterpartyStore;

    @Column(nullable = false, length = 28)
    private String movementType;

    @Column(nullable = false)
    private Integer qtyChange;

    @Column(nullable = false)
    private Integer balanceAfter;

    @Column(length = 64)
    private String referenceCode;

    @Column(length = 32)
    private String ipid;

    @Column(length = 300)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime movedAt = LocalDateTime.now();

    @Column(length = 80)
    private String movedBy;

    @PrePersist
    void beforeInsert() {
        if (movedAt == null) movedAt = LocalDateTime.now();
        if (movedBy == null || movedBy.isBlank()) {
            movedBy = SecurityUtils.currentUsernameOrSystem();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public StoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(StoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public StoreItem getItem() { return item; }
    public void setItem(StoreItem item) { this.item = item; }

    public StoreStockBatch getBatch() { return batch; }
    public void setBatch(StoreStockBatch batch) { this.batch = batch; }

    public StoreLocation getCounterpartyStore() { return counterpartyStore; }
    public void setCounterpartyStore(StoreLocation counterpartyStore) { this.counterpartyStore = counterpartyStore; }

    public String getMovementType() { return movementType; }
    public void setMovementType(String movementType) { this.movementType = movementType; }

    public Integer getQtyChange() { return qtyChange; }
    public void setQtyChange(Integer qtyChange) { this.qtyChange = qtyChange; }

    public Integer getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(Integer balanceAfter) { this.balanceAfter = balanceAfter; }

    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getMovedAt() { return movedAt; }
    public void setMovedAt(LocalDateTime movedAt) { this.movedAt = movedAt; }

    public String getMovedBy() { return movedBy; }
    public void setMovedBy(String movedBy) { this.movedBy = movedBy; }
}
