package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "mrd_rack_locations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_rack_code", columnNames = "rackCode")
    },
    indexes = {
        @Index(name = "idx_mrd_rack_active", columnList = "active")
    }
)
public class MrdRackLocation extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String rackCode;

    @Column(nullable = false, length = 100)
    private String roomName;

    @Column(nullable = false, length = 80)
    private String rackLabel;

    @Column(length = 80)
    private String shelfRange;

    @Column(nullable = false)
    private Integer capacity = 250;

    @Column(length = 400)
    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRackCode() { return rackCode; }
    public void setRackCode(String rackCode) { this.rackCode = rackCode; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public String getRackLabel() { return rackLabel; }
    public void setRackLabel(String rackLabel) { this.rackLabel = rackLabel; }

    public String getShelfRange() { return shelfRange; }
    public void setShelfRange(String shelfRange) { this.shelfRange = shelfRange; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
