package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "ip_ward_beds", uniqueConstraints = {
    @UniqueConstraint(name = "uk_ward_bed_number", columnNames = "bedNumber")
})
public class WardBed {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 64)
    private String wardName;

    @Column(nullable = false, unique = true, length = 32)
    private String bedNumber;

    @Column(nullable = false, length = 32)
    private String bedType;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(length = 32)
    private String currentIpid;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public String getBedType() { return bedType; }
    public void setBedType(String bedType) { this.bedType = bedType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCurrentIpid() { return currentIpid; }
    public void setCurrentIpid(String currentIpid) { this.currentIpid = currentIpid; }
}
