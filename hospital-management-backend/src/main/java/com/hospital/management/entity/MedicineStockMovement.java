package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "medicine_stock_movement",
    indexes = {
        @Index(name = "idx_med_mov_medicine", columnList = "medicine_id"),
        @Index(name = "idx_med_mov_batch", columnList = "batch_id"),
        @Index(name = "idx_med_mov_time", columnList = "movedAt")
    }
)
public class MedicineStockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_med_mov_medicine"))
    private MedicineMaster medicine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_med_mov_batch"))
    private MedicineStockBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_location_id", foreignKey = @ForeignKey(name = "fk_med_mov_store_loc"))
    private PharmacyStoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counterparty_store_id", foreignKey = @ForeignKey(name = "fk_med_mov_counterparty"))
    private PharmacyStoreLocation counterpartyStore;

    @Column(nullable = false, length = 24)
    private String movementType;

    @Column(nullable = false)
    private Integer qtyChange;

    @Column(nullable = false)
    private Integer balanceAfter;

    @Column(length = 64)
    private String referenceCode;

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
            movedBy = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public MedicineStockBatch getBatch() { return batch; }
    public void setBatch(MedicineStockBatch batch) { this.batch = batch; }

    public PharmacyStoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(PharmacyStoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public PharmacyStoreLocation getCounterpartyStore() { return counterpartyStore; }
    public void setCounterpartyStore(PharmacyStoreLocation counterpartyStore) { this.counterpartyStore = counterpartyStore; }

    public String getMovementType() { return movementType; }
    public void setMovementType(String movementType) { this.movementType = movementType; }

    public Integer getQtyChange() { return qtyChange; }
    public void setQtyChange(Integer qtyChange) { this.qtyChange = qtyChange; }

    public Integer getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(Integer balanceAfter) { this.balanceAfter = balanceAfter; }

    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getMovedAt() { return movedAt; }
    public void setMovedAt(LocalDateTime movedAt) { this.movedAt = movedAt; }

    public String getMovedBy() { return movedBy; }
    public void setMovedBy(String movedBy) { this.movedBy = movedBy; }
}
