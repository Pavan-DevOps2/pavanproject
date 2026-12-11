package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "pharmacy_store_locations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_pharm_store_code", columnNames = "storeCode")
    },
    indexes = {
        @Index(name = "idx_pharm_store_type", columnList = "storeType"),
        @Index(name = "idx_pharm_store_ward", columnList = "ward_id"),
        @Index(name = "idx_pharm_store_active", columnList = "active")
    }
)
public class PharmacyStoreLocation extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String storeCode;

    @Column(nullable = false, length = 120)
    private String storeName;

    @Column(nullable = false, length = 24)
    private String storeType = "WARD"; // MAIN_PHARMACY | WARD | OT | LAB | RADIOLOGY

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ward_id", foreignKey = @ForeignKey(name = "fk_pharm_store_ward"))
    private IpWard ward;

    @Column(length = 80)
    private String departmentName;

    @Column(nullable = false)
    private boolean allowDirectGrn = false;

    @Column(nullable = false)
    private boolean allowIndent = true;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStoreCode() { return storeCode; }
    public void setStoreCode(String storeCode) { this.storeCode = storeCode; }

    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }

    public String getStoreType() { return storeType; }
    public void setStoreType(String storeType) { this.storeType = storeType; }

    public IpWard getWard() { return ward; }
    public void setWard(IpWard ward) { this.ward = ward; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public boolean isAllowDirectGrn() { return allowDirectGrn; }
    public void setAllowDirectGrn(boolean allowDirectGrn) { this.allowDirectGrn = allowDirectGrn; }

    public boolean isAllowIndent() { return allowIndent; }
    public void setAllowIndent(boolean allowIndent) { this.allowIndent = allowIndent; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
