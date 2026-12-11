package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "store_locations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_store_loc_code", columnNames = "storeCode")
    },
    indexes = {
        @Index(name = "idx_store_loc_type", columnList = "storeType"),
        @Index(name = "idx_store_loc_ward", columnList = "ward_id"),
        @Index(name = "idx_store_loc_active", columnList = "active")
    }
)
public class StoreLocation extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String storeCode;

    @Column(nullable = false, length = 120)
    private String storeName;

    @Column(nullable = false, length = 24)
    private String storeType = "WARD"; // CENTRAL | PHARMACY | WARD | OT | LAB | RADIOLOGY | CSSD | GENERAL

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ward_id", foreignKey = @ForeignKey(name = "fk_store_loc_ward"))
    private IpWard ward;

    @Column(length = 80)
    private String departmentName;

    @Column(length = 40)
    private String costCenterCode;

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

    public String getCostCenterCode() { return costCenterCode; }
    public void setCostCenterCode(String costCenterCode) { this.costCenterCode = costCenterCode; }

    public boolean isAllowDirectGrn() { return allowDirectGrn; }
    public void setAllowDirectGrn(boolean allowDirectGrn) { this.allowDirectGrn = allowDirectGrn; }

    public boolean isAllowIndent() { return allowIndent; }
    public void setAllowIndent(boolean allowIndent) { this.allowIndent = allowIndent; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
