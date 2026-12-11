package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "ot_room",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_room_code", columnNames = "roomCode")
    },
    indexes = {
        @Index(name = "idx_ot_room_status", columnList = "status"),
        @Index(name = "idx_ot_room_active", columnList = "active")
    }
)
public class OtRoom extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String roomCode;

    @Column(nullable = false, length = 120)
    private String roomName;

    @Column(nullable = false, length = 24)
    private String roomType = "MAJOR"; // MAJOR | MINOR | EMERGENCY | SEPTIC | DAYCARE

    @Column(length = 40)
    private String floor;

    @Column(length = 120)
    private String specialty;

    @Column(nullable = false, length = 24)
    private String status = "AVAILABLE"; // AVAILABLE | IN_USE | CLEANING | FUMIGATION | MAINTENANCE

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate = new BigDecimal("2500.00");

    @Column(nullable = false)
    private Integer turnoverMinutes = 30;

    @Column(nullable = false)
    private boolean hepaCertified = true;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }

    public String getFloor() { return floor; }
    public void setFloor(String floor) { this.floor = floor; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public Integer getTurnoverMinutes() { return turnoverMinutes; }
    public void setTurnoverMinutes(Integer turnoverMinutes) { this.turnoverMinutes = turnoverMinutes; }

    public boolean isHepaCertified() { return hepaCertified; }
    public void setHepaCertified(boolean hepaCertified) { this.hepaCertified = hepaCertified; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
