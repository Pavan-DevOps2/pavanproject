package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "ip_wards", uniqueConstraints = {
    @UniqueConstraint(name = "uk_ip_ward_name", columnNames = "wardName")
})
public class IpWard {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String wardName;

    @Column(nullable = false, length = 80)
    private String departmentName;

    @Column(length = 40)
    private String floor;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public String getFloor() { return floor; }
    public void setFloor(String floor) { this.floor = floor; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
