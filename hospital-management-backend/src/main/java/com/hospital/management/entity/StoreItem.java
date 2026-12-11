package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "store_items",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_store_item_code", columnNames = "itemCode")
    },
    indexes = {
        @Index(name = "idx_store_item_name", columnList = "name"),
        @Index(name = "idx_store_item_group", columnList = "itemGroup"),
        @Index(name = "idx_store_item_med", columnList = "medicine_id"),
        @Index(name = "idx_store_item_active", columnList = "active")
    }
)
public class StoreItem extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String itemCode;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(length = 180)
    private String genericOrSpec;

    @Column(nullable = false, length = 32)
    private String itemGroup = "SURGICAL_CONSUMABLE"; // MEDICINE | SURGICAL_CONSUMABLE | IMPLANT | LAB_REAGENT | RADIOLOGY_SUPPLY | LINEN_CSSD | GENERAL

    @Column(nullable = false, length = 60)
    private String category = "CONSUMABLE";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicine_id", foreignKey = @ForeignKey(name = "fk_store_item_medicine"))
    private MedicineMaster medicine;

    @Column(length = 120)
    private String manufacturer;

    @Column(length = 24)
    private String hsnCode;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent = new BigDecimal("12.00");

    @Column(nullable = false, length = 24)
    private String uom = "NOS";

    @Column(nullable = false)
    private Integer packSize = 1;

    @Column(nullable = false)
    private boolean trackBatch = true;

    @Column(nullable = false)
    private boolean trackExpiry = true;

    @Column(nullable = false)
    private boolean isBillable = false;

    @Column(nullable = false)
    private Integer centralReorderLevel = 25;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal purchaseRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal mrp = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal saleRate = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGenericOrSpec() { return genericOrSpec; }
    public void setGenericOrSpec(String genericOrSpec) { this.genericOrSpec = genericOrSpec; }

    public String getItemGroup() { return itemGroup; }
    public void setItemGroup(String itemGroup) { this.itemGroup = itemGroup; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }

    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }

    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }

    public String getUom() { return uom; }
    public void setUom(String uom) { this.uom = uom; }

    public Integer getPackSize() { return packSize; }
    public void setPackSize(Integer packSize) { this.packSize = packSize; }

    public boolean isTrackBatch() { return trackBatch; }
    public void setTrackBatch(boolean trackBatch) { this.trackBatch = trackBatch; }

    public boolean isTrackExpiry() { return trackExpiry; }
    public void setTrackExpiry(boolean trackExpiry) { this.trackExpiry = trackExpiry; }

    public boolean isBillable() { return isBillable; }
    public void setBillable(boolean billable) { isBillable = billable; }

    public Integer getCentralReorderLevel() { return centralReorderLevel; }
    public void setCentralReorderLevel(Integer centralReorderLevel) { this.centralReorderLevel = centralReorderLevel; }

    public BigDecimal getPurchaseRate() { return purchaseRate; }
    public void setPurchaseRate(BigDecimal purchaseRate) { this.purchaseRate = purchaseRate; }

    public BigDecimal getMrp() { return mrp; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp; }

    public BigDecimal getSaleRate() { return saleRate; }
    public void setSaleRate(BigDecimal saleRate) { this.saleRate = saleRate; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
