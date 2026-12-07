package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "medicine_master",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_med_item_code", columnNames = "itemCode")
    },
    indexes = {
        @Index(name = "idx_med_name", columnList = "name"),
        @Index(name = "idx_med_generic", columnList = "genericName"),
        @Index(name = "idx_med_active", columnList = "active")
    }
)
public class MedicineMaster extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String itemCode;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 160)
    private String genericName;

    @Column(nullable = false, length = 40)
    private String category = "TABLET";

    @Column(length = 120)
    private String manufacturer;

    @Column(length = 24)
    private String hsnCode;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent = new BigDecimal("5.00");

    @Column(nullable = false, length = 24)
    private String scheduleType = "OTC";

    @Column(nullable = false, length = 24)
    private String unitName = "TAB";

    @Column(nullable = false)
    private Integer packSize = 1;

    @Column(nullable = false)
    private Integer reorderLevel = 20;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal mrp = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultSaleRate = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGenericName() { return genericName; }
    public void setGenericName(String genericName) { this.genericName = genericName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }

    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }

    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }

    public String getScheduleType() { return scheduleType; }
    public void setScheduleType(String scheduleType) { this.scheduleType = scheduleType; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public Integer getPackSize() { return packSize; }
    public void setPackSize(Integer packSize) { this.packSize = packSize; }

    public Integer getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(Integer reorderLevel) { this.reorderLevel = reorderLevel; }

    public BigDecimal getMrp() { return mrp; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp; }

    public BigDecimal getDefaultSaleRate() { return defaultSaleRate; }
    public void setDefaultSaleRate(BigDecimal defaultSaleRate) { this.defaultSaleRate = defaultSaleRate; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
