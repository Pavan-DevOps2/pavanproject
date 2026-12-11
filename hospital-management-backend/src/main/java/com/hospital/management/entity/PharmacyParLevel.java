package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "pharmacy_par_levels",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_pharm_par_loc_med", columnNames = {"store_location_id", "medicine_id"})
    }
)
public class PharmacyParLevel extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_par_loc"))
    private PharmacyStoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_par_med"))
    private MedicineMaster medicine;

    @Column(nullable = false)
    private Integer minQty = 5;

    @Column(nullable = false)
    private Integer reorderQty = 10;

    @Column(nullable = false)
    private Integer maxQty = 30;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PharmacyStoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(PharmacyStoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public Integer getMinQty() { return minQty; }
    public void setMinQty(Integer minQty) { this.minQty = minQty; }

    public Integer getReorderQty() { return reorderQty; }
    public void setReorderQty(Integer reorderQty) { this.reorderQty = reorderQty; }

    public Integer getMaxQty() { return maxQty; }
    public void setMaxQty(Integer maxQty) { this.maxQty = maxQty; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
