package com.hospital.management.entity;

import com.hospital.management.security.SecurityUtils;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "pharmacy_store_consumptions",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_pharm_cons_no", columnNames = "consumptionNo")
    },
    indexes = {
        @Index(name = "idx_pharm_cons_loc_time", columnList = "store_location_id, consumedAt"),
        @Index(name = "idx_pharm_cons_ipid", columnList = "ipid")
    }
)
public class PharmacyStoreConsumption extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String consumptionNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_cons_loc"))
    private PharmacyStoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_cons_med"))
    private MedicineMaster medicine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_cons_batch"))
    private MedicineStockBatch batch;

    @Column(nullable = false)
    private Integer qty;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String consumptionMode = "FLOOR_STOCK"; // FLOOR_STOCK | PATIENT_BILLABLE

    @Column(length = 32)
    private String ipid;

    @Column(length = 24)
    private String sourceModule = "NURSING";

    private Long billedChargeId;

    @Column(length = 300)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime consumedAt = LocalDateTime.now();

    @Column(length = 80)
    private String consumedBy;

    @PrePersist
    void beforeInsert() {
        if (consumedAt == null) consumedAt = LocalDateTime.now();
        if (consumedBy == null || consumedBy.isBlank()) {
            consumedBy = SecurityUtils.currentUsernameOrSystem();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getConsumptionNo() { return consumptionNo; }
    public void setConsumptionNo(String consumptionNo) { this.consumptionNo = consumptionNo; }

    public PharmacyStoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(PharmacyStoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public MedicineStockBatch getBatch() { return batch; }
    public void setBatch(MedicineStockBatch batch) { this.batch = batch; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }

    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }

    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }

    public String getConsumptionMode() { return consumptionMode; }
    public void setConsumptionMode(String consumptionMode) { this.consumptionMode = consumptionMode; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getSourceModule() { return sourceModule; }
    public void setSourceModule(String sourceModule) { this.sourceModule = sourceModule; }

    public Long getBilledChargeId() { return billedChargeId; }
    public void setBilledChargeId(Long billedChargeId) { this.billedChargeId = billedChargeId; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getConsumedAt() { return consumedAt; }
    public void setConsumedAt(LocalDateTime consumedAt) { this.consumedAt = consumedAt; }

    public String getConsumedBy() { return consumedBy; }
    public void setConsumedBy(String consumedBy) { this.consumedBy = consumedBy; }
}
