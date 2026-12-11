package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "mrd_deficiency_templates",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_def_item_code", columnNames = "itemCode")
    },
    indexes = {
        @Index(name = "idx_mrd_def_tpl_active", columnList = "active, displayOrder")
    }
)
public class MrdDeficiencyTemplate extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String itemCode;

    @Column(nullable = false, length = 160)
    private String itemName;

    @Column(nullable = false, length = 32)
    private String category = "CLINICAL";

    @Column(nullable = false)
    private boolean mandatory = true;

    @Column(nullable = false)
    private Integer defaultDueDays = 3;

    @Column(nullable = false)
    private Integer displayOrder = 10;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public boolean isMandatory() { return mandatory; }
    public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }

    public Integer getDefaultDueDays() { return defaultDueDays; }
    public void setDefaultDueDays(Integer defaultDueDays) { this.defaultDueDays = defaultDueDays; }

    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
