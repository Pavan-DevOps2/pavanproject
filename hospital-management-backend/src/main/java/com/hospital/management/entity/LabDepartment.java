package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_department",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_department_code", columnNames = "code")
    },
    indexes = {
        @Index(name = "idx_lab_dept_name", columnList = "name"),
        @Index(name = "idx_lab_dept_active", columnList = "active")
    }
)
public class LabDepartment extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 24)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Integer displayOrder = 1;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
