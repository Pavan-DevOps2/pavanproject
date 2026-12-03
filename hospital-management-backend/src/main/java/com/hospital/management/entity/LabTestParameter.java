package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_test_parameter",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_param_code", columnNames = {"test_id", "parameterCode"})
    },
    indexes = {
        @Index(name = "idx_lab_param_test_order", columnList = "test_id, displayOrder")
    }
)
public class LabTestParameter extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_param_test"))
    private LabTest test;

    @Column(nullable = false, length = 40)
    private String parameterCode;

    @Column(nullable = false, length = 140)
    private String parameterName;

    @Column(length = 100)
    private String groupHeader;

    @Column(length = 48)
    private String unit;

    @Column(nullable = false, length = 24)
    private String dataType = "NUMERIC";

    @Column(length = 500)
    private String allowedOptions;

    private Integer decimalPlaces = 2;

    @Column(nullable = false)
    private Integer displayOrder = 1;

    @Column(nullable = false)
    private boolean required = true;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabTest getTest() { return test; }
    public void setTest(LabTest test) { this.test = test; }

    public String getParameterCode() { return parameterCode; }
    public void setParameterCode(String parameterCode) { this.parameterCode = parameterCode; }

    public String getParameterName() { return parameterName; }
    public void setParameterName(String parameterName) { this.parameterName = parameterName; }

    public String getGroupHeader() { return groupHeader; }
    public void setGroupHeader(String groupHeader) { this.groupHeader = groupHeader; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getAllowedOptions() { return allowedOptions; }
    public void setAllowedOptions(String allowedOptions) { this.allowedOptions = allowedOptions; }

    public Integer getDecimalPlaces() { return decimalPlaces; }
    public void setDecimalPlaces(Integer decimalPlaces) { this.decimalPlaces = decimalPlaces; }

    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
