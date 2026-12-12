package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
    name = "ot_equipment_master",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_equip_code", columnNames = "equipmentCode")
    },
    indexes = {
        @Index(name = "idx_ot_equip_cat", columnList = "category"),
        @Index(name = "idx_ot_equip_active", columnList = "active")
    }
)
public class OtEquipmentMaster extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String equipmentCode;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(nullable = false, length = 24)
    private String category = "EQUIPMENT"; // EQUIPMENT | CSSD_TRAY

    @Column(nullable = false)
    private Integer totalQuantity = 1;

    @Column(length = 60)
    private String sterilizationBatch;

    @Column(length = 60)
    private String loadNumber;

    private LocalDate sterilizationDate;

    private LocalDate sterilizationExpiry;

    @Column(nullable = false, length = 24)
    private String status = "AVAILABLE"; // AVAILABLE | IN_USE | STERILIZING | MAINTENANCE

    @Column(length = 400)
    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEquipmentCode() { return equipmentCode; }
    public void setEquipmentCode(String equipmentCode) { this.equipmentCode = equipmentCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Integer getTotalQuantity() { return totalQuantity; }
    public void setTotalQuantity(Integer totalQuantity) { this.totalQuantity = totalQuantity; }

    public String getSterilizationBatch() { return sterilizationBatch; }
    public void setSterilizationBatch(String sterilizationBatch) { this.sterilizationBatch = sterilizationBatch; }

    public String getLoadNumber() { return loadNumber; }
    public void setLoadNumber(String loadNumber) { this.loadNumber = loadNumber; }

    public LocalDate getSterilizationDate() { return sterilizationDate; }
    public void setSterilizationDate(LocalDate sterilizationDate) { this.sterilizationDate = sterilizationDate; }

    public LocalDate getSterilizationExpiry() { return sterilizationExpiry; }
    public void setSterilizationExpiry(LocalDate sterilizationExpiry) { this.sterilizationExpiry = sterilizationExpiry; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
