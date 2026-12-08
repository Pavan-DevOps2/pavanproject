package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "rad_modality",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_rad_modality_code", columnNames = "modalityCode"),
        @UniqueConstraint(name = "uk_rad_modality_name", columnNames = "modalityName")
    },
    indexes = {
        @Index(name = "idx_rad_modality_type", columnList = "modalityType"),
        @Index(name = "idx_rad_modality_active", columnList = "active")
    }
)
public class RadiologyModality extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String modalityCode;

    @Column(nullable = false, length = 120)
    private String modalityName;

    @Column(nullable = false, length = 24)
    private String modalityType; // XRAY | USG | CT | MRI | ECG | ECHO | MAMMO | FLUORO

    @Column(length = 80)
    private String roomLocation;

    @Column(nullable = false)
    private Integer defaultTatHours = 4;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getModalityCode() { return modalityCode; }
    public void setModalityCode(String modalityCode) { this.modalityCode = modalityCode; }

    public String getModalityName() { return modalityName; }
    public void setModalityName(String modalityName) { this.modalityName = modalityName; }

    public String getModalityType() { return modalityType; }
    public void setModalityType(String modalityType) { this.modalityType = modalityType; }

    public String getRoomLocation() { return roomLocation; }
    public void setRoomLocation(String roomLocation) { this.roomLocation = roomLocation; }

    public Integer getDefaultTatHours() { return defaultTatHours; }
    public void setDefaultTatHours(Integer defaultTatHours) { this.defaultTatHours = defaultTatHours; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
