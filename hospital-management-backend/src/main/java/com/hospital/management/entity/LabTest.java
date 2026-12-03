package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "lab_test",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_test_code", columnNames = "testCode")
    },
    indexes = {
        @Index(name = "idx_lab_test_name", columnList = "testName"),
        @Index(name = "idx_lab_test_dept", columnList = "department_id"),
        @Index(name = "idx_lab_test_active", columnList = "active")
    }
)
public class LabTest extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String testCode;

    @Column(nullable = false, length = 160)
    private String testName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_test_dept"))
    private LabDepartment department;

    @Column(length = 80)
    private String testCategory;

    @Column(nullable = false, length = 32)
    private String testType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_sample_type_id", foreignKey = @ForeignKey(name = "fk_lab_test_default_sample"))
    private LabSampleType defaultSampleType;

    @Column(nullable = false)
    private Integer tatHours = 4;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal testPrice = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean outsourced = false;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }

    public String getTestName() { return testName; }
    public void setTestName(String testName) { this.testName = testName; }

    public LabDepartment getDepartment() { return department; }
    public void setDepartment(LabDepartment department) { this.department = department; }

    public String getTestCategory() { return testCategory; }
    public void setTestCategory(String testCategory) { this.testCategory = testCategory; }

    public String getTestType() { return testType; }
    public void setTestType(String testType) { this.testType = testType; }

    public LabSampleType getDefaultSampleType() { return defaultSampleType; }
    public void setDefaultSampleType(LabSampleType defaultSampleType) { this.defaultSampleType = defaultSampleType; }

    public Integer getTatHours() { return tatHours; }
    public void setTatHours(Integer tatHours) { this.tatHours = tatHours; }

    public BigDecimal getTestPrice() { return testPrice; }
    public void setTestPrice(BigDecimal testPrice) { this.testPrice = testPrice; }

    public boolean isOutsourced() { return outsourced; }
    public void setOutsourced(boolean outsourced) { this.outsourced = outsourced; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
