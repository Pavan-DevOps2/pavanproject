package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "store_par_levels",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_store_par_loc_item", columnNames = {"store_location_id", "item_id"})
    }
)
public class StoreParLevel extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_location_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_par_loc"))
    private StoreLocation storeLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_par_item"))
    private StoreItem item;

    @Column(nullable = false)
    private Integer minQty = 10;

    @Column(nullable = false)
    private Integer reorderQty = 20;

    @Column(nullable = false)
    private Integer maxQty = 50;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public StoreLocation getStoreLocation() { return storeLocation; }
    public void setStoreLocation(StoreLocation storeLocation) { this.storeLocation = storeLocation; }

    public StoreItem getItem() { return item; }
    public void setItem(StoreItem item) { this.item = item; }

    public Integer getMinQty() { return minQty; }
    public void setMinQty(Integer minQty) { this.minQty = minQty; }

    public Integer getReorderQty() { return reorderQty; }
    public void setReorderQty(Integer reorderQty) { this.reorderQty = reorderQty; }

    public Integer getMaxQty() { return maxQty; }
    public void setMaxQty(Integer maxQty) { this.maxQty = maxQty; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
